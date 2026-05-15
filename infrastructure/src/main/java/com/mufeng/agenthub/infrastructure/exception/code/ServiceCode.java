package com.mufeng.agenthub.infrastructure.exception.code;


import com.mufeng.agenthub.infrastructure.exception.ServiceException;

public interface ServiceCode extends ResultCode{
    default ServiceException failure() {
        return new ServiceException(this);
    }

    default ServiceException failure(Throwable cause) {
        return new ServiceException(this, cause);
    }
}
