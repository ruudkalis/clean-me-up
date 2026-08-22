package com.effcode.clean.me.rest.exception;

import java.util.List;

public class InvalidEmailRequestException extends RuntimeException {

    public InvalidEmailRequestException(List<String> violations) {
        super(String.join("; ", violations));
    }
}
