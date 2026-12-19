package com.shiguang.mall.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.shiguang.mall.common.BizException;
import com.shiguang.mall.config.AiProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;

/**
 * 硅基流动 OpenAI 兼容 API 适配：流式对话、工具调用、摘要与 bge-m3 嵌入。
 * 密钥只从环境变量/配置读取，不写入日志或响应。
 */
@Component
public class AiClient {
    private static final Logger log = LoggerFactory.getLogger(AiClient.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final AiProperties props;
    private final HttpClient http;

    public AiClient(AiProperties props) {
        this.props = props;
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .version(HttpClient.Version.HTTP_1_1)
                .build();
    }

    public boolean isConfigured() {
        return props.isConfigured();
    }

    public void requireConfigured() {
        if (!isConfigured()) {
            throw new BizException(HttpStatus.SERVICE_UNAVAILABLE, "AI_NOT_CONFIGURED",
                    "AI 服务尚未配置（SILICONFLOW_API_KEY），请稍后重试或提交人工工单");
        }
    }

    public record ToolCall(String id, String name, String arguments) {}

    public record StreamResult(String content, List<ToolCall> toolCalls, String finishReason,
                               int promptTokens, int completionTokens, String model, Integer firstDeltaMs) {}

    @FunctionalInterface
    public interface DeltaConsumer {
        void accept(String text);
    }

    public static class AiUpstreamException extends RuntimeException {
        private final String code;
        private final boolean retryable;

        public AiUpstreamException(String code, boolean retryable, String message) {
            super(message);
            this.code = code;
            this.retryable = retryable;
        }

        public String getCode() { return code; }
        public boolean isRetryable() { return retryable; }
    }

    public static class AiStreamCancelledException extends RuntimeException {
        public AiStreamCancelledException() { super("client stopped"); }
    }

    private URI uri(String path) {
        String base = props.getBaseUrl() == null ? "" : props.getBaseUrl().trim();
        while (base.endsWith("/")) base = base.substring(0, base.length() - 1);
        return URI.create(base + path);
    }

    private static final class ToolAcc {
        String id;
        final StringBuilder name = new StringBuilder();
        final StringBuilder args = new StringBuilder();
    }

    public StreamResult streamChat(List<Map<String, Object>> messages, List<Map<String, Object>> tools, Integer maxTokens,
                                   DeltaConsumer onDelta, BooleanSupplier cancelled) {
        return streamChat(messages, tools, maxTokens, onDelta, cancelled, null);
    }

    /**
     * @param forcedTool 非空时本轮强制调用指定工具（tool_choice=function），用于明确的转人工/投诉等意图；
     *                   为空时使用 tool_choice=auto。
     */
    public StreamResult streamChat(List<Map<String, Object>> messages, List<Map<String, Object>> tools, Integer maxTokens,
                                   DeltaConsumer onDelta, BooleanSupplier cancelled, String forcedTool) {
        requireConfigured();
        int maxAttempts = 3;
        AiUpstreamException last = null;
        boolean[] emittedText = {false};
        for (int attempt = 0; attempt < maxAttempts; attempt++) {
            if (cancelled != null && cancelled.getAsBoolean()) throw new AiStreamCancelledException();
            long startNanos = System.nanoTime();
            boolean[] anyTextThisAttempt = {false};
            Map<Integer, ToolAcc> toolAcc = new TreeMap<>();
            String[] finishReason = {null};
            int[] promptTokens = {0};
            int[] completionTokens = {0};
            String[] model = {props.getChatModel()};
            Integer[] firstDelta = {null};
            StringBuilder content = new StringBuilder();
            // 部分模型（如 Qwen2.5 在部分推理服务上）会在工具调用轮次把工具调用标记片段（如 "}"、"</tool_call>"）同时混入 delta.content：
            // 先短暂缓冲首段文本，一旦本轮出现 tool_calls 就丢弃该轮文本；正常回答轮次则按流式输出并在结束时冲刷剩余缓冲。
            StringBuilder pendingText = new StringBuilder();
            boolean[] toolDeltaSeen = {false};
            boolean[] contentFlushed = {false};
            java.util.function.Consumer<String> emitText = raw -> {
                if (raw == null) return;
                String clean = raw.replace("<tool_call>", "").replace("</tool_call>", "");
                if (clean.isEmpty()) return;
                if (!anyTextThisAttempt[0]) {
                    firstDelta[0] = (int) ((System.nanoTime() - startNanos) / 1_000_000);
                }
                anyTextThisAttempt[0] = true;
                emittedText[0] = true;
                content.append(clean);
                if (onDelta != null) onDelta.accept(clean);
            };
            try {
                Map<String, Object> body = new LinkedHashMap<>();
                body.put("model", props.getChatModel());
                body.put("messages", messages);
                body.put("stream", true);
                body.put("stream_options", Map.of("include_usage", true));
                body.put("enable_thinking", false);
                body.put("max_tokens", maxTokens == null ? props.getMaxTokens() : maxTokens);
                body.put("temperature", props.getTemperature());
                body.put("top_p", props.getTopP());
                if (tools != null && !tools.isEmpty()) {
                    body.put("tools", tools);
                    if (forcedTool != null && !forcedTool.isBlank()) {
                        body.put("tool_choice", Map.of("type", "function", "function", Map.of("name", forcedTool)));
                    } else {
                        body.put("tool_choice", "auto");
                    }
                }
                HttpRequest request = HttpRequest.newBuilder(uri("/chat/completions"))
                        .timeout(Duration.ofSeconds(180))
                        .header("Authorization", "Bearer " + props.getApiKey())
                        .header("Content-Type", "application/json")
                        .header("Accept", "text/event-stream")
                        .POST(HttpRequest.BodyPublishers.ofString(MAPPER.writeValueAsString(body), StandardCharsets.UTF_8))
                        .build();
                HttpResponse<InputStream> response = http.send(request, HttpResponse.BodyHandlers.ofInputStream());
                int status = response.statusCode();
                if (status < 200 || status >= 300) {
                    String errBody = readLimited(response.body(), 1000);
                    String traceId = response.headers().firstValue("x-siliconcloud-trace-id").orElse("-");
                    boolean retryable = status == 429 || status >= 500;
                    String code = (status == 401 || status == 403) ? "AI_UPSTREAM_AUTH" : (status == 429 ? "AI_UPSTREAM_RATE_LIMIT" : "AI_UPSTREAM_ERROR");
                    if (status == 408 || status == 504) code = "AI_UPSTREAM_TIMEOUT";
                    log.warn("AI 上游返回错误 status={} code={} traceId={} body={}", status, code, traceId, PiiMasker.truncate(errBody, 300));
                    last = new AiUpstreamException(code, retryable, "AI 服务暂时不可用");
                    if (retryable && attempt < maxAttempts - 1) {
                        sleepBackoff(attempt);
                        continue;
                    }
                    throw last;
                }
                try (InputStream in = response.body();
                     BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        if (cancelled != null && cancelled.getAsBoolean()) throw new AiStreamCancelledException();
                        if (line.isEmpty() || line.startsWith(":")) continue;
                        if (!line.startsWith("data:")) continue;
                        String payload = line.substring(5).trim();
                        if (payload.isEmpty()) continue;
                        if ("[DONE]".equals(payload)) break;
                        JsonNode node;
                        try {
                            node = MAPPER.readTree(payload);
                        } catch (Exception parse) {
                            continue;
                        }
                        if (node.has("error") && !node.get("error").isNull()) {
                            throw new AiUpstreamException("AI_UPSTREAM_ERROR", false, "AI 上游流返回错误");
                        }
                        if (node.has("model") && node.get("model").isTextual()) model[0] = node.get("model").asText();
                        JsonNode usage = node.get("usage");
                        if (usage != null && usage.isObject()) {
                            promptTokens[0] = usage.path("prompt_tokens").asInt(promptTokens[0]);
                            completionTokens[0] = usage.path("completion_tokens").asInt(completionTokens[0]);
                        }
                        JsonNode choices = node.get("choices");
                        if (choices == null || !choices.isArray() || choices.isEmpty()) continue;
                        JsonNode choice = choices.get(0);
                        if (choice.hasNonNull("finish_reason")) finishReason[0] = choice.get("finish_reason").asText();
                        JsonNode delta = choice.get("delta");
                        if (delta == null || !delta.isObject()) continue;
                        JsonNode toolCallsNode = delta.get("tool_calls");
                        boolean hasToolDelta = toolCallsNode != null && toolCallsNode.isArray() && !toolCallsNode.isEmpty();
                        if (hasToolDelta) {
                            toolDeltaSeen[0] = true;
                            pendingText.setLength(0);
                            for (JsonNode tc : toolCallsNode) {
                                int idx = tc.has("index") ? tc.get("index").asInt(0) : 0;
                                ToolAcc acc = toolAcc.computeIfAbsent(idx, k -> new ToolAcc());
                                if (tc.hasNonNull("id") && !tc.get("id").asText().isBlank()) acc.id = tc.get("id").asText();
                                JsonNode fn = tc.get("function");
                                if (fn != null) {
                                    if (fn.hasNonNull("name")) acc.name.append(fn.get("name").asText());
                                    if (fn.hasNonNull("arguments")) acc.args.append(fn.get("arguments").asText());
                                }
                            }
                        }
                        JsonNode textNode = delta.get("content");
                        if (textNode != null && textNode.isTextual() && !textNode.asText().isEmpty() && !toolDeltaSeen[0]) {
                            String text = textNode.asText();
                            if (contentFlushed[0]) {
                                emitText.accept(text);
                            } else {
                                pendingText.append(text);
                                if (pendingText.length() >= 12) {
                                    emitText.accept(pendingText.toString());
                                    pendingText.setLength(0);
                                    contentFlushed[0] = true;
                                }
                            }
                        }
                    }
                }
                if (!toolDeltaSeen[0] && pendingText.length() > 0) {
                    emitText.accept(pendingText.toString());
                    pendingText.setLength(0);
                }
                List<ToolCall> calls = new ArrayList<>();
                int seq = 0;
                for (ToolAcc acc : toolAcc.values()) {
                    if (acc.name.length() == 0) continue;
                    String id = acc.id == null || acc.id.isBlank() ? "call_" + seq : acc.id;
                    String args = acc.args.length() == 0 ? "{}" : acc.args.toString();
                    calls.add(new ToolCall(id, acc.name.toString(), args));
                    seq++;
                }
                return new StreamResult(content.toString(), calls, finishReason[0], promptTokens[0], completionTokens[0], model[0], firstDelta[0]);
            } catch (AiStreamCancelledException e) {
                throw e;
            } catch (AiUpstreamException e) {
                last = e;
                if (e.isRetryable() && !emittedText[0] && toolAcc.isEmpty() && attempt < maxAttempts - 1) {
                    sleepBackoff(attempt);
                    continue;
                }
                throw e;
            } catch (HttpTimeoutException e) {
                last = new AiUpstreamException("AI_UPSTREAM_TIMEOUT", true, "AI 服务响应超时");
                if (!emittedText[0] && toolAcc.isEmpty() && attempt < maxAttempts - 1) {
                    sleepBackoff(attempt);
                    continue;
                }
                throw last;
            } catch (ConnectException e) {
                last = new AiUpstreamException("AI_UPSTREAM_ERROR", true, "无法连接 AI 服务");
                if (!emittedText[0] && toolAcc.isEmpty() && attempt < maxAttempts - 1) {
                    sleepBackoff(attempt);
                    continue;
                }
                throw last;
            } catch (IOException e) {
                if (emittedText[0] || !toolAcc.isEmpty()) throw new AiUpstreamException("AI_UPSTREAM_ERROR", false, "AI 流读取失败");
                last = new AiUpstreamException("AI_UPSTREAM_ERROR", true, "AI 服务通信失败");
                if (attempt < maxAttempts - 1) {
                    sleepBackoff(attempt);
                    continue;
                }
                throw last;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new AiUpstreamException("AI_UPSTREAM_ERROR", false, "AI 请求被中断");
            }
        }
        throw last == null ? new AiUpstreamException("AI_UPSTREAM_ERROR", false, "AI 服务暂时不可用") : last;
    }

    public String chatOnce(List<Map<String, Object>> messages, int maxTokens) {
        return streamChat(messages, List.of(), maxTokens, t -> {}, () -> false).content();
    }

    /** 嵌入：每批 1–16 条，返回 1024 维向量；数量/顺序/维度不合法抛 KB_EMBEDDING_INVALID。 */
    public List<float[]> embed(List<String> inputs) {
        requireConfigured();
        if (inputs == null || inputs.isEmpty() || inputs.size() > 16) {
            throw new IllegalArgumentException("嵌入单批需为 1-16 条");
        }
        String bodyJson;
        try {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("model", props.getEmbeddingModel());
            body.put("input", inputs);
            body.put("encoding_format", "float");
            bodyJson = MAPPER.writeValueAsString(body);
        } catch (Exception e) {
            throw new IllegalStateException("嵌入请求序列化失败", e);
        }
        AiUpstreamException last = null;
        for (int attempt = 0; attempt < 3; attempt++) {
            try {
                HttpRequest request = HttpRequest.newBuilder(uri("/embeddings"))
                        .timeout(Duration.ofSeconds(30))
                        .header("Authorization", "Bearer " + props.getApiKey())
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(bodyJson, StandardCharsets.UTF_8))
                        .build();
                HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                int status = response.statusCode();
                if (status < 200 || status >= 300) {
                    boolean retryable = status == 429 || status >= 500;
                    String code = (status == 401 || status == 403) ? "AI_UPSTREAM_AUTH" : (status == 429 ? "AI_UPSTREAM_RATE_LIMIT" : "AI_UPSTREAM_ERROR");
                    log.warn("嵌入接口返回错误 status={} code={}", status, code);
                    last = new AiUpstreamException(code, retryable, "嵌入服务暂时不可用");
                    if (retryable && attempt < 2) { sleepBackoff(attempt); continue; }
                    throw last;
                }
                JsonNode root = MAPPER.readTree(response.body());
                JsonNode data = root.get("data");
                int dim = props.getEmbeddingDim();
                if (data == null || !data.isArray() || data.size() != inputs.size()) {
                    throw new BizException(HttpStatus.UNPROCESSABLE_ENTITY, "KB_EMBEDDING_INVALID", "嵌入返回数量与输入不一致");
                }
                List<float[]> vectors = new ArrayList<>();
                for (int i = 0; i < data.size(); i++) {
                    JsonNode item = data.get(i);
                    if (item.has("index") && item.get("index").isNumber() && item.get("index").asInt() != i) {
                        throw new BizException(HttpStatus.UNPROCESSABLE_ENTITY, "KB_EMBEDDING_INVALID", "嵌入返回顺序与输入不一致");
                    }
                    JsonNode emb = item.get("embedding");
                    if (emb == null || !emb.isArray() || emb.size() != dim) {
                        throw new BizException(HttpStatus.UNPROCESSABLE_ENTITY, "KB_EMBEDDING_INVALID", "嵌入向量维度必须为 " + dim);
                    }
                    float[] vec = new float[dim];
                    for (int d = 0; d < dim; d++) {
                        JsonNode v = emb.get(d);
                        if (v == null || !v.isNumber()) {
                            throw new BizException(HttpStatus.UNPROCESSABLE_ENTITY, "KB_EMBEDDING_INVALID", "嵌入向量格式不合法");
                        }
                        vec[d] = (float) v.asDouble();
                    }
                    vectors.add(vec);
                }
                return vectors;
            } catch (BizException e) {
                throw e;
            } catch (AiUpstreamException e) {
                last = e;
                if (e.isRetryable() && attempt < 2) { sleepBackoff(attempt); continue; }
                throw e;
            } catch (HttpTimeoutException e) {
                last = new AiUpstreamException("AI_UPSTREAM_TIMEOUT", true, "嵌入服务响应超时");
                if (attempt < 2) { sleepBackoff(attempt); continue; }
                throw last;
            } catch (IOException e) {
                last = new AiUpstreamException("AI_UPSTREAM_ERROR", true, "嵌入服务通信失败");
                if (attempt < 2) { sleepBackoff(attempt); continue; }
                throw last;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new AiUpstreamException("AI_UPSTREAM_ERROR", false, "嵌入请求被中断");
            }
        }
        throw last == null ? new AiUpstreamException("AI_UPSTREAM_ERROR", false, "嵌入服务暂时不可用") : last;
    }

    private void sleepBackoff(int attempt) {
        try {
            Thread.sleep(attempt == 0 ? 500 : 1500);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AiUpstreamException("AI_UPSTREAM_ERROR", false, "请求被中断");
        }
    }

    private String readLimited(InputStream in, int max) {
        try (InputStream stream = in) {
            byte[] bytes = stream.readNBytes(max);
            return new String(bytes, StandardCharsets.UTF_8);
        } catch (Exception e) {
            return "";
        }
    }

    /** 将 float 向量编码为 IEEE-754 单精度小端序字节。 */
    public static byte[] floatsToLittleEndian(float[] vec) {
        java.nio.ByteBuffer buf = java.nio.ByteBuffer.allocate(vec.length * 4).order(java.nio.ByteOrder.LITTLE_ENDIAN);
        for (float v : vec) buf.putFloat(v);
        return buf.array();
    }

    public static float[] littleEndianToFloats(byte[] bytes, int dim) {
        java.nio.ByteBuffer buf = java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN);
        float[] vec = new float[dim];
        for (int i = 0; i < dim; i++) vec[i] = buf.getFloat();
        return vec;
    }
}
