package com.shiguang.mall.ai;

import com.shiguang.mall.ai.KbChunker.ChunkDraft;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 知识文档分块纯函数测试：Markdown 标题路径、短段落合并、长段落切分与硬切分重叠。
 */
class KbChunkerTest {
    @Test
    void blankInputReturnsNoChunks() {
        assertTrue(KbChunker.chunk(null, "标题").isEmpty());
        assertTrue(KbChunker.chunk("   \n\t  ", "标题").isEmpty());
    }

    @Test
    void headingsProduceTitlePathPrefixesAndResetSubLevels() {
        String md = """
                # 配送说明
                ## 发货时间
                下单后 48 小时内发货。
                ## 配送范围
                全国大部分地区可配送。
                # 售后政策
                支持 7 天无理由退货（不影响二次销售）。
                """;
        List<ChunkDraft> chunks = KbChunker.chunk(md, "默认标题");
        assertEquals(3, chunks.size());
        assertEquals("配送说明 > 发货时间", chunks.get(0).titlePath());
        assertTrue(chunks.get(0).content().startsWith("配送说明 > 发货时间\n下单后 48 小时内发货。"));
        assertEquals("配送说明 > 配送范围", chunks.get(1).titlePath());
        assertTrue(chunks.get(1).content().startsWith("配送说明 > 配送范围\n全国大部分地区可配送。"));
        assertEquals("售后政策", chunks.get(2).titlePath());
        assertTrue(chunks.get(2).content().startsWith("售后政策\n支持 7 天无理由退货"));
        for (ChunkDraft c : chunks) assertTrue(c.content().length() <= 1000);
    }

    @Test
    void fallbackTitleIsUsedWhenNoHeadingExists() {
        List<ChunkDraft> chunks = KbChunker.chunk("这是一段没有标题的说明文字。\r\n第二行内容。", "商品保养通识");
        assertEquals(1, chunks.size());
        assertEquals("商品保养通识", chunks.get(0).titlePath());
        assertTrue(chunks.get(0).content().startsWith("商品保养通识\n这是一段没有标题的说明文字。\n第二行内容。"));
    }

    @Test
    void shortParagraphsUnderSameHeadingAreMerged() {
        String p1 = "甲".repeat(120);
        String p2 = "乙".repeat(120);
        String p3 = "丙".repeat(120);
        String md = "# 常见问题\n" + p1 + "\n\n" + p2 + "\n\n" + p3;
        List<ChunkDraft> chunks = KbChunker.chunk(md, "FAQ");
        assertEquals(1, chunks.size());
        String content = chunks.get(0).content();
        assertTrue(content.startsWith("常见问题\n"));
        assertTrue(content.contains(p1 + "\n" + p2 + "\n" + p3));
        assertTrue(content.length() <= 1000);
    }

    @Test
    void longSectionSplitsBySentenceAndKeepsChunkLimit() {
        String sentence = "这是一段用于测试知识库分块的说明文字，包含足够长度。";
        String paragraph = sentence.repeat(80);
        String md = "# 长文档\n" + paragraph;
        List<ChunkDraft> chunks = KbChunker.chunk(md, "其他");
        assertTrue(chunks.size() >= 2, "长段落应拆分为多个分块");
        for (ChunkDraft c : chunks) {
            assertEquals("长文档", c.titlePath());
            assertTrue(c.content().startsWith("长文档\n"));
            assertTrue(c.content().length() <= 1000, "分块长度不能超过 1000，实际 " + c.content().length());
        }
        long totalBody = chunks.stream().mapToLong(c -> c.content().length() - "长文档\n".length()).sum();
        assertTrue(totalBody >= paragraph.length());
    }

    @Test
    void hardSplitPreservesEightyCharOverlap() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 2500; i++) sb.append((char) ('a' + (i % 26)));
        String text = sb.toString();
        List<ChunkDraft> chunks = KbChunker.chunk("# 标题\n" + text, "正文");
        assertEquals(3, chunks.size());
        String prefix = "标题\n";
        String b1 = chunks.get(0).content().substring(prefix.length());
        String b2 = chunks.get(1).content().substring(prefix.length());
        String b3 = chunks.get(2).content().substring(prefix.length());
        assertEquals(997, b1.length());
        assertEquals(997, b2.length());
        assertEquals(666, b3.length());
        assertEquals(text.substring(0, 997), b1);
        assertEquals(text.substring(917, 1914), b2);
        assertEquals(text.substring(1834), b3);
        // 相邻分块保留 80 字重叠
        assertEquals(b1.substring(b1.length() - 80), b2.substring(0, 80));
        assertEquals(b2.substring(b2.length() - 80), b3.substring(0, 80));
        for (ChunkDraft c : chunks) assertTrue(c.content().length() <= 1000);
    }

    @Test
    void veryLongTitlePathIsTruncated() {
        String title = "超长标题".repeat(30);
        List<ChunkDraft> chunks = KbChunker.chunk("正文内容。", title);
        assertEquals(1, chunks.size());
        assertTrue(chunks.get(0).titlePath().length() <= 150);
    }
}
