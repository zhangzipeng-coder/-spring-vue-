package com.shiguang.mall.ai;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * PII 脱敏：18 位身份证、16–19 位银行卡、11 位手机号，保留前 3 后 4，中间以 * 掩码。
 */
public final class PiiMasker {
    private static final Pattern ID_CARD = Pattern.compile("(?<!\\d)(\\d{3})\\d{11}([\\dXx]{4})(?!\\d)");
    private static final Pattern BANK_CARD = Pattern.compile("(?<!\\d)(\\d{3})\\d{9,12}(\\d{4})(?!\\d)");
    private static final Pattern PHONE = Pattern.compile("(?<!\\d)(1[3-9]\\d)\\d{4}(\\d{4})(?!\\d)");

    private PiiMasker() {}

    public static String mask(String text) {
        if (text == null || text.isEmpty()) return text;
        String s = maskPattern(text, ID_CARD);
        s = maskPattern(s, BANK_CARD);
        s = maskPattern(s, PHONE);
        return s;
    }

    private static String maskPattern(String text, Pattern pattern) {
        Matcher m = pattern.matcher(text);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            String full = m.group();
            int stars = Math.max(0, full.length() - 7);
            String replacement = m.group(1) + "*".repeat(stars) + m.group(2);
            m.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    public static String maskReceiverName(String name) {
        if (name == null || name.isEmpty()) return "***";
        int cpCount = name.codePointCount(0, name.length());
        if (cpCount <= 1) return name + "*";
        int firstEnd = name.offsetByCodePoints(0, 1);
        return name.substring(0, firstEnd) + "*".repeat(cpCount - 1);
    }

    public static String maskPhone(String phone) {
        if (phone == null) return null;
        if (phone.length() < 7) return "****";
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }

    public static String truncate(String text, int max) {
        if (text == null) return null;
        if (text.length() <= max) return text;
        if (max <= 0) return "";
        return text.substring(0, max) + "…";
    }
}
