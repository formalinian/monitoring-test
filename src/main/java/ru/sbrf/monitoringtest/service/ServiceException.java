package ru.sbrf.monitoringtest.service;

import lombok.Getter;

@Getter
public class ServiceException extends RuntimeException {
    private final Error error;

    public ServiceException(Error error, Object detail) {
        this(error, null, detail);
    }

    public ServiceException(Error error, Throwable cause, Object detail) {
        super(error + " " + detail, cause);
        this.error = error;
    }

    public enum Error {
        JSON_PROCESSING_EXCEPTION,
        JSON_SERIALIZING_EXCEPTION,
        TASK_REPOSITORY_NOT_FOUND,
        TASK_NOT_FOUND,
        REPOSITORY_NOT_FOUND,
        OBJECT_NOT_SAVED,
        UNKNOWN_TASK_CODE,
        ERROR_WHILE_APPLYING_PATCH
    }
}
