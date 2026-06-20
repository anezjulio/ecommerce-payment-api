package com.easycommerce.payment.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

public record Payment(
    String id,
    String provider,
    String providerPaymentId,
    String externalReference,
    String description,
    BigDecimal amount,
    String currency,
    PaymentStatus status,
    String providerStatus,
    String payerEmail,
    Instant createdAt,
    Instant updatedAt,
    Map<String, Object> providerResponse
) {
    public Payment withStatus(PaymentStatus nextStatus, String nextProviderStatus, Map<String, Object> nextProviderResponse) {
        return new Payment(
            id,
            provider,
            providerPaymentId,
            externalReference,
            description,
            amount,
            currency,
            nextStatus,
            nextProviderStatus,
            payerEmail,
            createdAt,
            Instant.now(),
            nextProviderResponse
        );
    }
}

