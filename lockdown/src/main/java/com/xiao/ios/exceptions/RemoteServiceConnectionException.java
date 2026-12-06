package com.xiao.ios.exceptions;

import java.io.IOException;

public class RemoteServiceConnectionException extends IOException  {

    public RemoteServiceConnectionException(String errorMessage) {
        super(errorMessage);
    }

    public RemoteServiceConnectionException(String errorMessage, Throwable cause) {
        super(errorMessage, cause);
    }
}
