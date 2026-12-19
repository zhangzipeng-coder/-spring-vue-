package com.shiguang.mall.ai;

import com.shiguang.mall.config.AiProperties;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RAG 纯函数测试：追问查询改写、关键词召回门槛与引用解析（5.5 / 5.10）。
 */
class RagCitationTest {
    private static RagService rag() {
        return new RagService(null, null, null, new AiProperties());
    }

    private static RagService.RagSnippet snippet(int index, long docId, String title, String content) {
        String snip = content.length() > 120 ? content.substring(0, 120) : content;
        return new RagService.RagSnippet(index, docId, 200L, 300L + index, title, content, snip);
    }

    @Test
    void followUpQuestionCombinesWithPreviousMessageOnlyForShortReferences() {
        RagService rag = rag();
        String prev = "轻量钛合金保温杯 450ml 保温效果怎么样";
        assertEquals(prev + " 这款还有吗", rag.buildQuery("这款还有吗", prev));
        // 超过 20 字直接作为独立查询
        String longQuestion = "配送需要多久？我想了解发货时间与偏远地区的配送安排";
        assertEquals(longQuestion, rag.buildQuery(longQuestion, prev));
        // 短句但不含指代词，不拼接上下文
        assertEquals("配送需要多久", rag.buildQuery("配送需要多久", prev));
        assertEquals("", rag.buildQuery("  ", prev));
        assertEquals(200, rag.buildQuery("a".repeat(250), null).length());
    }

    @Test
    void keywordEligibleRejectsStopWordOnlyOrPunctuationQueries() {
        RagService rag = rag();
        assertFalse(rag.keywordEligible(null));
        assertFalse(rag.keywordEligible("？"));
        assertFalse(rag.keywordEligible("a"));
        assertFalse(rag.keywordEligible("你好"));
        assertFalse(rag.keywordEligible("请问一下"));
        assertTrue(rag.keywordEligible("配送多久"));
        assertTrue(rag.keywordEligible("保温杯"));
    }

    @Test
    void parseCitationsKeepsOnlyReferencedValidSnippetsOnceInOrder() {
        RagService.RagSnippet s1 = snippet(1, 101L, "配送说明", "下单后 48 小时内发货，偏远地区可能顺延。");
        RagService.RagSnippet s2 = snippet(2, 102L, "退款说明", "模拟支付订单取消后原路退回，不产生真实扣款。");
        long before = RagService.INVALID_CITATION_COUNT.get();
        String answer = "配送一般 48 小时内发货[1]，模拟支付不产生真实扣款[2]，补充说明[1]，越界引用[3]。";
        List<Map<String, Object>> cites = RagService.parseCitations(answer, List.of(s1, s2));

        assertEquals(2, cites.size());
        assertEquals(1, cites.get(0).get("index"));
        assertEquals(101L, cites.get(0).get("docId"));
        assertEquals("配送说明", cites.get(0).get("title"));
        assertEquals(s1.snippet(), cites.get(0).get("snippet"));
        assertEquals(2, cites.get(1).get("index"));
        assertEquals("退款说明", cites.get(1).get("title"));
        assertEquals(before + 1, RagService.INVALID_CITATION_COUNT.get(), "越界引用 [3] 应计数但不返回");

        List<Map<String, Object>> reversed = RagService.parseCitations("先看[2]，再看[1]。", List.of(s1, s2));
        assertEquals(List.of(2, 1), reversed.stream().map(m -> m.get("index")).toList());
    }

    @Test
    void parseCitationsReturnsEmptyWhenNoValidReferences() {
        RagService.RagSnippet s1 = snippet(1, 101L, "配送说明", "内容");
        assertTrue(RagService.parseCitations("没有任何引用", List.of(s1)).isEmpty());
        assertTrue(RagService.parseCitations(null, List.of(s1)).isEmpty());
        assertTrue(RagService.parseCitations("引用[1]", null).isEmpty());
        assertTrue(RagService.parseCitations("引用[1]", List.of()).isEmpty());
        // 未在正文出现的片段不返回
        assertTrue(RagService.parseCitations("只有文字", List.of(s1)).isEmpty());
    }
}
