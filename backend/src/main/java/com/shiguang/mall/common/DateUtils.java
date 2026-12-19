package com.shiguang.mall.common;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;

public final class DateUtils {
    private DateUtils() {}

    public static LocalDateTime startOfDay(LocalDate date) {
        return date.atStartOfDay();
    }

    public static LocalDateTime endExclusive(LocalDate date) {
        return date.plusDays(1).atStartOfDay();
    }

    public static LocalDate parseDate(String text, String field) {
        try {
            return LocalDate.parse(text);
        } catch (DateTimeParseException e) {
            throw BizException.validation(field + " 日期格式应为 yyyy-MM-dd");
        }
    }

    public static DateRange range(String from, String to) {
        LocalDate today = LocalDate.now();
        LocalDate toDate = (to == null || to.isBlank()) ? today : parseDate(to.trim(), "to");
        LocalDate fromDate = (from == null || from.isBlank()) ? toDate.minusDays(6) : parseDate(from.trim(), "from");
        if (fromDate.isAfter(toDate)) throw BizException.validation("开始日期不能晚于结束日期");
        if (ChronoUnit.DAYS.between(fromDate, toDate) + 1 > 90) throw BizException.validation("统计区间不能超过 90 天");
        return new DateRange(fromDate, toDate, fromDate.atStartOfDay(), toDate.plusDays(1).atStartOfDay());
    }

    public record DateRange(LocalDate from, LocalDate to, LocalDateTime start, LocalDateTime endExclusive) {}

    public static Double ratio(long numerator, long denominator) {
        if (denominator <= 0) return null;
        return BigDecimal.valueOf(numerator).divide(BigDecimal.valueOf(denominator), 4, RoundingMode.HALF_UP).doubleValue();
    }

    public static double round4(double value) {
        return BigDecimal.valueOf(value).setScale(4, RoundingMode.HALF_UP).doubleValue();
    }

    public static double round6(double value) {
        return BigDecimal.valueOf(value).setScale(6, RoundingMode.HALF_UP).doubleValue();
    }
}
