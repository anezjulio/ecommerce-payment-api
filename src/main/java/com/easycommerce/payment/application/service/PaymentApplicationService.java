package com.easycommerce.payment.application.service;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.easycommerce.payment.application.port.in.PaymentUseCase;
import com.easycommerce.payment.application.port.out.PaymentProviderPort;
import com.easycommerce.payment.application.port.out.PaymentProviderPort.ProviderPaymentResult;
import com.easycommerce.payment.application.port.out.PaymentProviderPort.ProviderReversalResult;
import com.easycommerce.payment.application.port.out.PaymentRepositoryPort;
import com.easycommerce.payment.domain.exception.PaymentNotFoundException;
import com.easycommerce.payment.domain.model.Payment;
import com.easycommerce.payment.domain.model.PaymentReversal;
import com.easycommerce.payment.domain.model.PaymentStatus;

@Service
public class PaymentApplicationService implements PaymentUseCase {

    private static final String DEFAULT_CURRENCY = "ARS";

    private final PaymentProviderPort paymentProvider;

    private final PaymentRepositoryPort paymentRepository;

    public PaymentApplicationService(PaymentProviderPort paymentProvider, PaymentRepositoryPort paymentRepository) {
        this.paymentProvider = paymentProvider;
        this.paymentRepository = paymentRepository;
    }

    @Override
    public Payment process(ProcessPaymentCommand command, String idempotencyKey) {
        ProviderPaymentResult result = paymentProvider.process(command, resolveIdempotencyKey(idempotencyKey));
        Instant now = Instant.now();
        Payment payment = new Payment(
            UUID.randomUUID().toString(),
            result.provider(),
            result.providerPaymentId(),
            command.externalReference(),
            command.description(),
            command.amount(),
            normalizeCurrency(command.currency()),
            result.status(),
            result.providerStatus(),
            command.payerEmail(),
            now,
            now,
            result.rawResponse()
        );
        return paymentRepository.save(payment);
    }

    @Override
    public Payment get(String paymentId) {
        return paymentRepository.findById(paymentId)
            .or(() -> paymentRepository.findByProviderPaymentId(paymentId))
            .or(() -> paymentProvider.find(paymentId).map(this::fromProviderResult))
            .orElseThrow(() -> new PaymentNotFoundException(paymentId));
    }

    @Override
    public PaymentReversal reverse(String paymentId, ReversePaymentCommand command, String idempotencyKey) {
        Payment payment = get(paymentId);
        ProviderReversalResult result = paymentProvider.reverse(
            payment.providerPaymentId(),
            command,
            resolveIdempotencyKey(idempotencyKey)
        );

        PaymentReversal reversal = new PaymentReversal(
            UUID.randomUUID().toString(),
            payment.id(),
            result.provider(),
            result.providerPaymentId(),
            result.providerReversalId(),
            result.amount(),
            result.status(),
            result.providerStatus(),
            Instant.now(),
            result.rawResponse()
        );
        paymentRepository.saveReversal(reversal);

        PaymentStatus nextStatus = command.amount() == null ? PaymentStatus.REFUNDED : PaymentStatus.PARTIALLY_REFUNDED;
        paymentRepository.save(payment.withStatus(nextStatus, result.providerStatus(), result.rawResponse()));
        return reversal;
    }

    private Payment fromProviderResult(ProviderPaymentResult result) {
        Instant now = Instant.now();
        Payment payment = new Payment(
            UUID.randomUUID().toString(),
            result.provider(),
            result.providerPaymentId(),
            stringValue(result.rawResponse(), "external_reference"),
            stringValue(result.rawResponse(), "description"),
            null,
            DEFAULT_CURRENCY,
            result.status(),
            result.providerStatus(),
            null,
            now,
            now,
            result.rawResponse()
        );
        return paymentRepository.save(payment);
    }

    private String resolveIdempotencyKey(String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            return UUID.randomUUID().toString();
        }
        return idempotencyKey;
    }

    private String normalizeCurrency(String currency) {
        if (currency == null || currency.isBlank()) {
            return DEFAULT_CURRENCY;
        }
        return currency.toUpperCase();
    }

    private String stringValue(Map<String, Object> source, String key) {
        Object value = source.get(key);
        return value == null ? null : value.toString();
    }
}

