package com.shiguang.mall.ai;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/** SSE 输出封装：事件顺序由调用方保证；写入失败视为客户端断开。 */
public class SseWriter {
    private final OutputStream out;
    private final com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
    private volatile boolean closed = false;

    public SseWriter(OutputStream out) {
        this.out = out;
    }

    public synchronized void send(String event, Object data) {
        if (closed) throw new AiClient.AiStreamCancelledException();
        try {
            String json = mapper.writeValueAsString(data);
            String payload = "event: " + event + "\ndata: " + json + "\n\n";
            out.write(payload.getBytes(StandardCharsets.UTF_8));
            out.flush();
        } catch (IOException e) {
            closed = true;
            throw new AiClient.AiStreamCancelledException();
        }
    }

    public synchronized void comment(String comment) {
        if (closed) return;
        try {
            out.write((": " + comment + "\n\n").getBytes(StandardCharsets.UTF_8));
            out.flush();
        } catch (IOException e) {
            closed = true;
        }
    }

    public boolean isClosed() {
        return closed;
    }

    public void markClosed() {
        this.closed = true;
    }
}
