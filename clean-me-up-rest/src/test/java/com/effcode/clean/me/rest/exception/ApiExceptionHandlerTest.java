package com.effcode.clean.me.rest.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.converter.HttpMessageNotReadableException;

import static org.assertj.core.api.Assertions.assertThat;

class ApiExceptionHandlerTest {

    @Test
    void convertsMalformedJsonToBadRequest() {
        var response = new ApiExceptionHandler().badRequest(new HttpMessageNotReadableException("invalid JSON"));

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody()).isNull();
    }
}
