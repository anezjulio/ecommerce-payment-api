package com.easycommerce.payment.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

public record PaymentReversal(
    String id,
    String paymentId,
    String provider,
    String providerPaymentId,
    String providerReversalId,
    BigDecimal amount,
    ReversalStatus status,
    String providerStatus,
    Instant createdAt,
    Map<String, Object> providerResponse
) {
}

