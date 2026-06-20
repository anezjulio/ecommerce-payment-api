package com.easycommerce.payment.adapter.in.web;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.support.WebExchangeBindException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.easycommerce.payment.domain.exception.PaymentNotFoundException;
import com.easycommerce.payment.domain.exception.PaymentProviderException;

@RestControllerAdvice
public class RestExceptionHandler {

    @ExceptionHandler(PaymentNotFoundException.class)
    ResponseEntity<ApiError> handleNotFound(PaymentNotFoundException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
            .body(ApiError.of(404, "not_found", exception.getMessage()));
    }

    @ExceptionHandler(PaymentProviderException.class)
    ResponseEntity<ApiError> handleProvider(PaymentProviderException exception) {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
            .body(ApiError.of(502, "payment_provider_error", exception.getMessage()));
    }

    @ExceptionHandler(WebExchangeBindException.class)
    ResponseEntity<ApiError> handleValidation(WebExchangeBindException exception) {
        List<String> details = exception.getFieldErrors().stream()
            .map(this::formatFieldError)
            .toList();
        return ResponseEntity.badRequest()
            .body(ApiError.of(400, "validation_error", "Invalid payment request", details));
    }

    private String formatFieldError(FieldError error) {
        return error.getField() + " " + error.getDefaultMessage();
    }
}

