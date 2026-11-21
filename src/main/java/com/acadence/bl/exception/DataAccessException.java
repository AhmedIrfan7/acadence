package com.acadence.bl.exception;

public class DataAccessException extends AcadenceException {

    public DataAccessException(String message, Throwable cause) {
        super(message);
        initCause(cause);
    }
}
