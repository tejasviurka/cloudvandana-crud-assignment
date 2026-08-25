package com.cloudvandana.crud.exception;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.HttpStatusCodeException;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Map<String, Object>> handleApiException(ApiException ex) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", ex.getMessage());
        if (ex.getDetails() != null) body.put("details", ex.getDetails());
        return ResponseEntity.status(ex.getStatus()).body(body);
    }

    // Bubbles up from RestTemplate calls to the Salesforce REST API (validation errors,
    // bad IDs, permission errors, etc.) — forward Salesforce's own error body to the client.
    @ExceptionHandler(HttpStatusCodeException.class)
    public ResponseEntity<Map<String, Object>> handleSalesforceError(HttpStatusCodeException ex) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", "Salesforce request failed");
        body.put("details", ex.getResponseBodyAsString());
        return ResponseEntity.status(ex.getStatusCode()).body(body);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGeneric(Exception ex) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", "Internal server error");
        body.put("details", ex.getMessage());
        return ResponseEntity.internalServerError().body(body);
    }
}
