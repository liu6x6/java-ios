package com.xiao.ios.exceptions;

public class UnexpectedXPCResponseException extends Exception {
    public UnexpectedXPCResponseException(String errorMessage) {
        super(errorMessage);
    }
}
