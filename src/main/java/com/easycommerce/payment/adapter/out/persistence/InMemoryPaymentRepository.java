package com.easycommerce.payment.adapter.out.persistence;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import org.springframework.stereotype.Repository;

import com.easycommerce.payment.application.port.out.PaymentRepositoryPort;
import com.easycommerce.payment.domain.model.Payment;
import com.easycommerce.payment.domain.model.PaymentReversal;

@Repository
public class InMemoryPaymentRepository implements PaymentRepositoryPort {

    private final ConcurrentMap<String, Payment> payments = new ConcurrentHashMap<>();

    private final ConcurrentMap<String, PaymentReversal> reversals = new ConcurrentHashMap<>();

    @Override
    public Payment save(Payment payment) {
        payments.put(payment.id(), payment);
        return payment;
    }

    @Override
    public PaymentReversal saveReversal(PaymentReversal reversal) {
        reversals.put(reversal.id(), reversal);
        return reversal;
    }

    @Override
    public Optional<Payment> findById(String id) {
        return Optional.ofNullable(payments.get(id));
    }

    @Override
    public Optional<Payment> findByProviderPaymentId(String providerPaymentId) {
        return payments.values().stream()
            .filter((payment) -> providerPaymentId.equals(payment.providerPaymentId()))
            .findFirst();
    }
}

