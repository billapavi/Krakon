package com.example.krakon.exception;

import org.springframework.http.HttpStatus;

public class ResourceNotFoundException extends TradingException {

    public ResourceNotFoundException(String resource, String id) {
        super(resource + " not found with id: " + id, HttpStatus.NOT_FOUND);
    }
}
