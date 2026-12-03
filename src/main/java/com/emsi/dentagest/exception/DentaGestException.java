package com.emsi.dentagest.exception;

public class DentaGestException extends RuntimeException {

    public DentaGestException(String message) {
        super(message);
    }

    public DentaGestException(String message, Throwable cause) {
        super(message, cause);
    }
}