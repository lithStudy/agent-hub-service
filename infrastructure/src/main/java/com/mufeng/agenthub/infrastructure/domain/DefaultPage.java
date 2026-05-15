package com.mufeng.agenthub.infrastructure.domain;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

public class DefaultPage<T> implements Page<T> {
    private static final long serialVersionUID = -4756313854202560259L;
    public static final int DEFAULT_TOTAL_PAGES = 1;
    public static final int DEFAULT_TOTAL_COUNT = 0;
    private int pageNumber;
    private int pageSize;
    private int totalPages;
    private long totalCount;
    private List<T> results;

    public DefaultPage() {
        this.results = Collections.emptyList();
        this.totalPages = 1;
        this.totalCount = 0L;
        this.pageNumber = 1;
        this.pageSize = 20;
    }

    public DefaultPage(int pageNumber, int pageSize, List<T> results, long totalCount) {
        this.pageNumber = pageNumber;
        this.pageSize = pageSize;
        this.totalCount = totalCount;
        this.results = Objects.nonNull(results) ? results : Collections.emptyList();
        this.totalPages = pageSize != 0 && totalCount != 0L ? (int)Math.ceil((double)totalCount / (double)this.pageSize) : 1;
    }

    public DefaultPage(Pageable pageable, List<T> results, long totalCount) {
        this(pageable.getPageNumber(), pageable.getPageSize(), results, totalCount);
    }

    public int getPageNumber() {
        return this.pageNumber;
    }

    public int getPageSize() {
        return this.pageSize;
    }

    public long getTotalCount() {
        return this.totalCount;
    }

    public List<T> getResults() {
        return this.results;
    }

    public int getTotalPages() {
        return this.totalPages;
    }

    public void setPageNumber(int pageNumber) {
        this.pageNumber = pageNumber;
    }

    public void setPageSize(int pageSize) {
        this.pageSize = pageSize;
    }

    public void setTotalPages(int totalPages) {
        this.totalPages = totalPages;
    }

    public void setTotalCount(long totalCount) {
        this.totalCount = totalCount;
    }

    public void setResults(List<T> results) {
        this.results = Objects.nonNull(results) ? results : Collections.emptyList();
    }

    public <S> Page<S> map(Function<? super T, ? extends S> converter) {
        return new DefaultPage(this.pageNumber, this.pageSize, Objects.nonNull(this.results) ? (List)this.results.stream().map(converter).collect(Collectors.toList()) : Collections.emptyList(), this.totalCount);
    }

    public String toString() {
        return "DefaultPage{pageNumber=" + this.pageNumber + ", pageSize=" + this.pageSize + ", totalPages=" + this.totalPages + ", totalCount=" + this.totalCount + ", results=" + this.results + '}';
    }
}