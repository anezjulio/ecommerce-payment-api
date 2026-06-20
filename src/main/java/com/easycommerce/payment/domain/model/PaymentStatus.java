package com.easycommerce.payment.domain.model;

public enum PaymentStatus {
    CREATED,
    PENDING,
    APPROVED,
    REJECTED,
    CANCELLED,
    REFUNDED,
    PARTIALLY_REFUNDED,
    UNKNOWN
}

