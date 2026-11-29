package com.klu.apigateway.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Global exception handler for the API Gateway providing structured error responses
 * for downstream service unavailability, timeouts, and unknown routes.
 */
@RestControllerAdvice
public class GlobalGatewayExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalGatewayExceptionHandler.class);

    @ExceptionHandler({ResourceAccessException.class, ConnectException.class, SocketTimeoutException.class, IllegalStateException.class})
    public ResponseEntity<Map<String, Object>> handleDownstreamUnavailable(Exception ex, HttpServletRequest request) {
        log.error("Gateway downstream error on {}: {}", request.getRequestURI(), ex.getMessage());
        boolean isTimeout = ex instanceof SocketTimeoutException
                || (ex.getMessage() != null && ex.getMessage().toLowerCase().contains("timed out"));
        HttpStatus status = isTimeout ? HttpStatus.GATEWAY_TIMEOUT : HttpStatus.SERVICE_UNAVAILABLE;
        String errorLabel = isTimeout ? "Gateway Timeout" : "Service Unavailable";
        String message = isTimeout
                ? "Downstream microservice timed out while processing the request"
                : "Downstream microservice is temporarily unreachable";

        return ResponseEntity.status(status).body(buildBody(status, errorLabel, message, request.getRequestURI()));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<Map<String, Object>> handleNotFound(NoResourceFoundException ex, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                buildBody(HttpStatus.NOT_FOUND, "Not Found", "Requested gateway route or resource does not exist", request.getRequestURI())
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGenericError(Exception ex, HttpServletRequest request) {
        log.error("Unhandled gateway exception on {}: {}", request.getRequestURI(), ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(
                buildBody(HttpStatus.INTERNAL_SERVER_ERROR, "Gateway Error", "An unexpected gateway error occurred", request.getRequestURI())
        );
    }

    private Map<String, Object> buildBody(HttpStatus status, String error, String message, String path) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("status", status.value());
        body.put("error", error);
        body.put("message", message);
        body.put("path", path);
        return body;
    }
}
