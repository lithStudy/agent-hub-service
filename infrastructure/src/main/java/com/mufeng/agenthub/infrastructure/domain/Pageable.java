package com.mufeng.agenthub.infrastructure.domain;

import java.io.Serializable;

public interface Pageable extends Serializable {
    int getPageNumber();

    int getPageSize();

    void setPageNumber(int pageNumber);

    void setPageSize(int pageSize);
}

