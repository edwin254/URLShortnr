package com.urlshortener.exception;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

class ApiExceptionHandlerTests {

    private final ApiExceptionHandler handler = new ApiExceptionHandler();

    @Test
    void mapsDatabaseOutagesToServiceUnavailable() {
        ResponseEntity<ApiExceptionHandler.ApiError> response = handler.handleDatabaseUnavailable(
                new DataAccessResourceFailureException("database is offline")
        );

        assertThat(response.getStatusCode().value()).isEqualTo(503);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo(503);
    }

    @Test
    void mapsUnexpectedErrorsToInternalServerError() {
        ResponseEntity<ApiExceptionHandler.ApiError> response = handler.handleUnexpected(
                new IllegalStateException("boom")
        );

        assertThat(response.getStatusCode().value()).isEqualTo(500);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo(500);
        assertThat(response.getBody().message()).isEqualTo(
                "Something went wrong. Please try again."
        );
    }
}
