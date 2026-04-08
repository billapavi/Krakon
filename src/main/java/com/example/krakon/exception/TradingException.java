package com.example.krakon.exception;

import org.springframework.http.HttpStatus;

public class TradingException extends RuntimeException {

    private final HttpStatus status;

    public TradingException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
