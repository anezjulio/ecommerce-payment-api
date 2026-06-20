package com.easycommerce.payment.application.port.in;

import java.math.BigDecimal;
import java.util.Map;

import com.easycommerce.payment.domain.model.Payment;
import com.easycommerce.payment.domain.model.PaymentReversal;

public interface PaymentUseCase {

    Payment process(ProcessPaymentCommand command, String idempotencyKey);

    Payment get(String paymentId);

    PaymentReversal reverse(String paymentId, ReversePaymentCommand command, String idempotencyKey);

    record ProcessPaymentCommand(
        String externalReference,
        String description,
        BigDecimal amount,
        String currency,
        String payerEmail,
        String paymentMethodId,
        String token,
        Integer installments,
        String issuerId,
        Map<String, Object> metadata
    ) {
    }

    record ReversePaymentCommand(BigDecimal amount, String reason, Map<String, Object> metadata) {
    }
}

