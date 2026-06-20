package com.easycommerce.payment.adapter.out.mock;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.easycommerce.payment.application.port.in.PaymentUseCase.ProcessPaymentCommand;
import com.easycommerce.payment.application.port.in.PaymentUseCase.ReversePaymentCommand;
import com.easycommerce.payment.application.port.out.PaymentProviderPort;
import com.easycommerce.payment.domain.model.PaymentStatus;
import com.easycommerce.payment.domain.model.ReversalStatus;

@Component
@ConditionalOnProperty(prefix = "payment", name = "provider", havingValue = "mock", matchIfMissing = true)
public class MockPaymentProvider implements PaymentProviderPort {

    private static final String PROVIDER = "mock";

    private final ConcurrentMap<String, ProviderPaymentResult> payments = new ConcurrentHashMap<>();

    @Override
    public ProviderPaymentResult process(ProcessPaymentCommand command, String idempotencyKey) {
        String providerPaymentId = "mock-pay-" + UUID.randomUUID();
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("id", providerPaymentId);
        response.put("status", "approved");
        response.put("external_reference", command.externalReference());
        response.put("description", command.description());
        response.put("transaction_amount", command.amount());
        response.put("currency_id", command.currency());
        response.put("payer_email", command.payerEmail());
        response.put("idempotency_key", idempotencyKey);
        response.put("created_at", Instant.now().toString());

        ProviderPaymentResult result = new ProviderPaymentResult(
            PROVIDER,
            providerPaymentId,
            PaymentStatus.APPROVED,
            "approved",
            response
        );
        payments.put(providerPaymentId, result);
        return result;
    }

    @Override
    public Optional<ProviderPaymentResult> find(String providerPaymentId) {
        return Optional.ofNullable(payments.get(providerPaymentId));
    }

    @Override
    public ProviderReversalResult reverse(String providerPaymentId, ReversePaymentCommand command, String idempotencyKey) {
        BigDecimal amount = command.amount();
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("id", "mock-ref-" + UUID.randomUUID());
        response.put("payment_id", providerPaymentId);
        response.put("amount", amount);
        response.put("status", "approved");
        response.put("reason", command.reason());
        response.put("idempotency_key", idempotencyKey);
        response.put("created_at", Instant.now().toString());

        return new ProviderReversalResult(
            PROVIDER,
            providerPaymentId,
            response.get("id").toString(),
            amount,
            ReversalStatus.APPROVED,
            "approved",
            response
        );
    }
}

