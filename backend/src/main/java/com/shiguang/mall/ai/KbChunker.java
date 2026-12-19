package com.shiguang.mall.ai;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 知识库分块：按 Markdown 标题（#/##/###）与空行拆段，短段落合并至不少于 300 字，
 * 超长段落按句切分（上限 1000 字，含标题前缀），硬切分保留 80 字重叠。
 */
public final class KbChunker {
    private static final Pattern HEADING = Pattern.compile("^(#{1,3})\\s+(.+?)\\s*#*\\s*$");
    private static final int TARGET_MIN = 300;
    private static final int MAX_CHUNK = 1000;
    private static final int OVERLAP = 80;

    private KbChunker() {}

    public record ChunkDraft(String content, String titlePath) {}

    public static List<ChunkDraft> chunk(String markdown, String fallbackTitle) {
        List<ChunkDraft> result = new ArrayList<>();
        if (markdown == null || markdown.trim().isEmpty()) return result;
        String text = markdown.replace("\r\n", "\n").replace('\r', '\n');
        String[] titles = new String[4];
        titles[1] = fallbackTitle == null || fallbackTitle.isBlank() ? "知识文档" : fallbackTitle.trim();
        List<String> paragraphs = new ArrayList<>();
        String[] currentPath = {pathOf(titles)};
        StringBuilder para = new StringBuilder();
        String[] lines = text.split("\n", -1);
        for (String line : lines) {
            Matcher m = HEADING.matcher(line.trim());
            if (m.matches()) {
                flushParagraph(para, paragraphs);
                if (!paragraphs.isEmpty()) {
                    emitSection(result, currentPath[0], paragraphs);
                    paragraphs.clear();
                }
                int level = m.group(1).length();
                titles[level] = m.group(2).trim();
                for (int l = level + 1; l <= 3; l++) titles[l] = null;
                currentPath[0] = pathOf(titles);
                continue;
            }
            if (line.trim().isEmpty()) {
                flushParagraph(para, paragraphs);
            } else {
                if (para.length() > 0) para.append('\n');
                para.append(line.trim());
            }
        }
        flushParagraph(para, paragraphs);
        if (!paragraphs.isEmpty()) emitSection(result, currentPath[0], paragraphs);
        return result;
    }

    private static String pathOf(String[] titles) {
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= 3; i++) {
            if (titles[i] == null || titles[i].isBlank()) continue;
            if (sb.length() > 0) sb.append(" > ");
            sb.append(titles[i].trim());
        }
        String p = sb.toString();
        return p.length() > 150 ? p.substring(0, 150) : p;
    }

    private static void flushParagraph(StringBuilder para, List<String> paragraphs) {
        if (para.length() > 0) {
            String p = para.toString().trim();
            if (!p.isEmpty()) paragraphs.add(p);
            para.setLength(0);
        }
    }

    private static void emitSection(List<ChunkDraft> result, String titlePath, List<String> paragraphs) {
        String prefix = titlePath.isEmpty() ? "" : titlePath + "\n";
        if (prefix.length() > 180) {
            titlePath = titlePath.substring(0, 180);
            prefix = titlePath + "\n";
        }
        int maxBody = MAX_CHUNK - prefix.length();
        List<String> pieces = new ArrayList<>();
        for (String p : paragraphs) {
            if (p.length() <= 700 && p.length() <= maxBody) {
                pieces.add(p);
            } else {
                pieces.addAll(splitLongParagraph(p, maxBody));
            }
        }
        StringBuilder current = new StringBuilder();
        for (String piece : pieces) {
            if (piece.length() > maxBody) piece = piece.substring(0, maxBody);
            if (current.length() == 0) {
                current.append(piece);
            } else if (current.length() < TARGET_MIN && current.length() + 1 + piece.length() <= maxBody) {
                current.append('\n').append(piece);
            } else {
                result.add(new ChunkDraft(prefix + current, titlePath));
                current.setLength(0);
                current.append(piece);
            }
        }
        if (current.length() > 0) result.add(new ChunkDraft(prefix + current, titlePath));
    }

    private static List<String> splitLongParagraph(String paragraph, int maxLen) {
        List<String> sentences = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (int i = 0; i < paragraph.length(); i++) {
            char c = paragraph.charAt(i);
            cur.append(c);
            if (c == '。' || c == '！' || c == '？' || c == '!' || c == '?' || c == '；' || c == ';' || c == '\n') {
                String s = cur.toString().trim();
                if (!s.isEmpty()) sentences.add(s);
                cur.setLength(0);
            }
        }
        if (cur.length() > 0) {
            String s = cur.toString().trim();
            if (!s.isEmpty()) sentences.add(s);
        }
        List<String> pieces = new ArrayList<>();
        StringBuilder piece = new StringBuilder();
        for (String sentence : sentences) {
            if (sentence.length() > maxLen) {
                if (piece.length() > 0) {
                    pieces.add(piece.toString());
                    piece.setLength(0);
                }
                pieces.addAll(hardSplit(sentence, maxLen));
            } else if (piece.length() + sentence.length() + 1 <= maxLen) {
                if (piece.length() > 0) piece.append('\n');
                piece.append(sentence);
            } else {
                if (piece.length() > 0) {
                    pieces.add(piece.toString());
                    piece.setLength(0);
                }
                piece.append(sentence);
            }
        }
        if (piece.length() > 0) pieces.add(piece.toString());
        return pieces;
    }

    private static List<String> hardSplit(String text, int maxLen) {
        List<String> pieces = new ArrayList<>();
        int step = Math.max(1, maxLen - OVERLAP);
        int start = 0;
        while (start < text.length()) {
            int end = Math.min(text.length(), start + maxLen);
            pieces.add(text.substring(start, end));
            if (end == text.length()) break;
            start += step;
        }
        return pieces;
    }
}
