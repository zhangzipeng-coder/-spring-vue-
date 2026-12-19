package com.shiguang.mall.common;

import java.util.List;

public record PageResult<T>(List<T> list, long total, int page, int size) {
    public static int normalizePage(Integer page) {
        return page == null || page < 1 ? 1 : page;
    }

    public static int normalizeSize(Integer size, int defaultSize) {
        int s = size == null ? defaultSize : size;
        if (s < 1) throw BizException.validation("size 必须大于 0");
        return Math.min(s, 50);
    }
}
