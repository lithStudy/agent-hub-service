package com.mufeng.agenthub.infrastructure.domain;

import java.io.Serializable;

public class PageQuery implements Pageable, Serializable {
    private static final long serialVersionUID = -8882187050736891728L;
    public static final int DEFAULT_PAGE_SIZE = 20;
    public static final int MAX_PAGE_SIZE = 200;
    public static final int DEFAULT_PAGE_NUMBER = 1;
    private int pageNumber;
    private int pageSize;
    private boolean lockedOffset;
    private int offset;

    public PageQuery() {
        this.pageSize = 20;
        this.pageNumber = 1;
    }

    public PageQuery(int pageNumber, int pageSize) {
        if (pageNumber < 1) {
            throw new IllegalArgumentException("Page index must not be less than one!");
        } else if (pageSize < 1) {
            throw new IllegalArgumentException("Page size must not be less than one!");
        } else {
            this.pageNumber = pageNumber;
            this.pageSize = pageSize > 200 ? 200 : pageSize;
        }
    }

    public void lockOffset() {
        this.lockedOffset = true;
        this.offset = (this.pageNumber - 1) * this.pageSize;
    }

    public void unlockOffset() {
        this.lockedOffset = false;
    }

    public int getPageNumber() {
        return this.pageNumber;
    }

    public int getPageSize() {
        return this.pageSize;
    }

    public int getOffset() {
        return this.lockedOffset ? this.offset : (this.pageNumber - 1) * this.pageSize;
    }

    public void setPageNumber(int pageNumber) {
        if (pageNumber < 1) {
            throw new IllegalArgumentException("Page index must not be less than one!");
        } else {
            this.pageNumber = pageNumber;
        }
    }

    public void setPageSize(int pageSize) {
        if (pageSize < 1) {
            throw new IllegalArgumentException("Page size must not be less than one!");
        } else {
            this.pageSize = pageSize > 200 ? 200 : pageSize;
        }
    }

    public String toString() {
        return "PageQuery{pageNumber=" + this.pageNumber + ", pageSize=" + this.pageSize + '}';
    }
}
