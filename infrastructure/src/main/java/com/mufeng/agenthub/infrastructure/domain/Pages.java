package com.mufeng.agenthub.infrastructure.domain;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class Pages {
    public Pages() {
    }

    public static <T, S> Page<S> page(Pageable pageable, List<T> results, long totalCount, Function<? super T, ? extends S> converter) {
        return page(pageable, Objects.nonNull(results) ? (List)results.stream().map(converter).collect(Collectors.toList()) : Collections.emptyList(), totalCount);
    }

    public static <T> Page<T> page(Pageable pageable, List<T> results, long totalCount) {
        return new DefaultPage(pageable, results, totalCount);
    }

}