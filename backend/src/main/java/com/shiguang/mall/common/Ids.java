package com.shiguang.mall.common;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

public final class Ids {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private Ids() {}

    public static String uuid32() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    public static String uuid36() {
        return UUID.randomUUID().toString();
    }

    public static String orderNo() {
        return "ORD" + TS.format(LocalDateTime.now()) + String.format("%04d", RANDOM.nextInt(10000));
    }

    public static String ticketNo() {
        return "TK" + TS.format(LocalDateTime.now()) + String.format("%04d", RANDOM.nextInt(10000));
    }
}
