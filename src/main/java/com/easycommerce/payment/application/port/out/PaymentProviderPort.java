package com.easycommerce.payment.application.port.out;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;

import com.easycommerce.payment.application.port.in.PaymentUseCase.ProcessPaymentCommand;
import com.easycommerce.payment.application.port.in.PaymentUseCase.ReversePaymentCommand;
import com.easycommerce.payment.domain.model.PaymentStatus;
import com.easycommerce.payment.domain.model.ReversalStatus;

public interface PaymentProviderPort {

    ProviderPaymentResult process(ProcessPaymentCommand command, String idempotencyKey);

    Optional<ProviderPaymentResult> find(String providerPaymentId);

    ProviderReversalResult reverse(String providerPaymentId, ReversePaymentCommand command, String idempotencyKey);

    record ProviderPaymentResult(
        String provider,
        String providerPaymentId,
        PaymentStatus status,
        String providerStatus,
        Map<String, Object> rawResponse
    ) {
    }

    record ProviderReversalResult(
        String provider,
        String providerPaymentId,
        String providerReversalId,
        BigDecimal amount,
        ReversalStatus status,
        String providerStatus,
        Map<String, Object> rawResponse
    ) {
    }
}

