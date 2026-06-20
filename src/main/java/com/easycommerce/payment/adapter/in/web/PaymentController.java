package com.easycommerce.payment.adapter.in.web;

import java.math.BigDecimal;
import java.util.Map;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.easycommerce.payment.application.port.in.PaymentUseCase;
import com.easycommerce.payment.application.port.in.PaymentUseCase.ProcessPaymentCommand;
import com.easycommerce.payment.application.port.in.PaymentUseCase.ReversePaymentCommand;
import com.easycommerce.payment.domain.model.Payment;
import com.easycommerce.payment.domain.model.PaymentReversal;
import com.easycommerce.payment.domain.model.PaymentStatus;
import com.easycommerce.payment.domain.model.ReversalStatus;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentUseCase paymentUseCase;

    public PaymentController(PaymentUseCase paymentUseCase) {
        this.paymentUseCase = paymentUseCase;
    }

    @PostMapping
    public ResponseEntity<PaymentResponse> process(
        @Valid @RequestBody ProcessPaymentRequest request,
        @RequestHeader(name = "X-Idempotency-Key", required = false) String idempotencyKey
    ) {
        Payment payment = paymentUseCase.process(request.toCommand(), idempotencyKey);
        return ResponseEntity.status(HttpStatus.CREATED).body(PaymentResponse.from(payment));
    }

    @GetMapping("/{paymentId}")
    public PaymentResponse get(@PathVariable String paymentId) {
        return PaymentResponse.from(paymentUseCase.get(paymentId));
    }

    @PostMapping("/{paymentId}/reversals")
    public ResponseEntity<ReversalResponse> reverse(
        @PathVariable String paymentId,
        @Valid @RequestBody ReversePaymentRequest request,
        @RequestHeader(name = "X-Idempotency-Key", required = false) String idempotencyKey
    ) {
        PaymentReversal reversal = paymentUseCase.reverse(paymentId, request.toCommand(), idempotencyKey);
        return ResponseEntity.status(HttpStatus.CREATED).body(ReversalResponse.from(reversal));
    }

    public record ProcessPaymentRequest(
        @NotBlank String externalReference,
        @NotBlank String description,
        @NotNull @Positive BigDecimal amount,
        String currency,
        @NotBlank @Email String payerEmail,
        @NotBlank String paymentMethodId,
        String token,
        @Positive Integer installments,
        String issuerId,
        Map<String, Object> metadata
    ) {
        ProcessPaymentCommand toCommand() {
            return new ProcessPaymentCommand(
                externalReference,
                description,
                amount,
                currency,
                payerEmail,
                paymentMethodId,
                token,
                installments,
                issuerId,
                metadata
            );
        }
    }

    public record ReversePaymentRequest(
        @Positive BigDecimal amount,
        String reason,
        Map<String, Object> metadata
    ) {
        ReversePaymentCommand toCommand() {
            return new ReversePaymentCommand(amount, reason, metadata);
        }
    }

    public record PaymentResponse(
        String id,
        String provider,
        String providerPaymentId,
        String externalReference,
        String description,
        BigDecimal amount,
        String currency,
        PaymentStatus status,
        String providerStatus,
        String payerEmail
    ) {
        static PaymentResponse from(Payment payment) {
            return new PaymentResponse(
                payment.id(),
                payment.provider(),
                payment.providerPaymentId(),
                payment.externalReference(),
                payment.description(),
                payment.amount(),
                payment.currency(),
                payment.status(),
                payment.providerStatus(),
                payment.payerEmail()
            );
        }
    }

    public record ReversalResponse(
        String id,
        String paymentId,
        String provider,
        String providerPaymentId,
        String providerReversalId,
        BigDecimal amount,
        ReversalStatus status,
        String providerStatus
    ) {
        static ReversalResponse from(PaymentReversal reversal) {
            return new ReversalResponse(
                reversal.id(),
                reversal.paymentId(),
                reversal.provider(),
                reversal.providerPaymentId(),
                reversal.providerReversalId(),
                reversal.amount(),
                reversal.status(),
                reversal.providerStatus()
            );
        }
    }
}

