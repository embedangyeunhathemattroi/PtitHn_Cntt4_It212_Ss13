package com.example.ptit_hn_cntt4_it212_ss13.exception;

public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}
