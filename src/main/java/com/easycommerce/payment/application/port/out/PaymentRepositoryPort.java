package com.easycommerce.payment.application.port.out;

import java.util.Optional;

import com.easycommerce.payment.domain.model.Payment;
import com.easycommerce.payment.domain.model.PaymentReversal;

public interface PaymentRepositoryPort {

    Payment save(Payment payment);

    PaymentReversal saveReversal(PaymentReversal reversal);

    Optional<Payment> findById(String id);

    Optional<Payment> findByProviderPaymentId(String providerPaymentId);
}

