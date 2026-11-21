package com.acadence.bl.exception;

public class ValidationException extends AcadenceException {

    private String field;

    public ValidationException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
