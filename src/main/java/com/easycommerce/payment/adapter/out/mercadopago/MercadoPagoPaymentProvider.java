package com.easycommerce.payment.adapter.out.mercadopago;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import com.easycommerce.payment.application.port.in.PaymentUseCase.ProcessPaymentCommand;
import com.easycommerce.payment.application.port.in.PaymentUseCase.ReversePaymentCommand;
import com.easycommerce.payment.application.port.out.PaymentProviderPort;
import com.easycommerce.payment.domain.exception.PaymentProviderException;
import com.easycommerce.payment.domain.model.PaymentStatus;
import com.easycommerce.payment.domain.model.ReversalStatus;

import reactor.core.publisher.Mono;

@Component
@ConditionalOnProperty(prefix = "payment", name = "provider", havingValue = "mercadopago")
public class MercadoPagoPaymentProvider implements PaymentProviderPort {

    private static final String PROVIDER = "mercadopago";

    private static final ParameterizedTypeReference<Map<String, Object>> MAP_TYPE = new ParameterizedTypeReference<>() {
    };

    private final MercadoPagoProperties properties;

    private final WebClient webClient;

    public MercadoPagoPaymentProvider(MercadoPagoProperties properties, WebClient.Builder webClientBuilder) {
        this.properties = properties;
        if (isBlank(properties.getAccessToken())) {
            throw new PaymentProviderException("MP_ACCESS_TOKEN is required when PAYMENT_PROVIDER=mercadopago");
        }
        this.webClient = webClientBuilder
            .baseUrl(properties.getBaseUrl())
            .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + properties.getAccessToken())
            .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
            .build();
    }

    @Override
    public ProviderPaymentResult process(ProcessPaymentCommand command, String idempotencyKey) {
        Map<String, Object> response = webClient.post()
            .uri("/v1/payments")
            .header("X-Idempotency-Key", idempotencyKey)
            .bodyValue(createPaymentPayload(command))
            .retrieve()
            .onStatus((status) -> status.isError(), (clientResponse) -> clientResponse.bodyToMono(String.class)
                .flatMap((body) -> Mono.error(new PaymentProviderException("MercadoPago payment error: " + body))))
            .bodyToMono(MAP_TYPE)
            .block(Duration.ofMillis(properties.getRequestTimeoutMs()));

        if (response == null) {
            throw new PaymentProviderException("MercadoPago returned an empty payment response");
        }
        return toPaymentResult(response);
    }

    @Override
    public Optional<ProviderPaymentResult> find(String providerPaymentId) {
        try {
            Map<String, Object> response = webClient.get()
                .uri("/v1/payments/{id}", providerPaymentId)
                .retrieve()
                .onStatus(HttpStatus.NOT_FOUND::equals, (clientResponse) -> Mono.error(new PaymentProviderException("not-found")))
                .onStatus((status) -> status.isError(), (clientResponse) -> clientResponse.bodyToMono(String.class)
                    .flatMap((body) -> Mono.error(new PaymentProviderException("MercadoPago query error: " + body))))
                .bodyToMono(MAP_TYPE)
                .block(Duration.ofMillis(properties.getRequestTimeoutMs()));

            return response == null ? Optional.empty() : Optional.of(toPaymentResult(response));
        } catch (PaymentProviderException exception) {
            if ("not-found".equals(exception.getMessage())) {
                return Optional.empty();
            }
            throw exception;
        }
    }

    @Override
    public ProviderReversalResult reverse(String providerPaymentId, ReversePaymentCommand command, String idempotencyKey) {
        Map<String, Object> payload = new LinkedHashMap<>();
        if (command.amount() != null) {
            payload.put("amount", command.amount());
        }
        if (command.metadata() != null && !command.metadata().isEmpty()) {
            payload.put("metadata", command.metadata());
        }

        Map<String, Object> response = webClient.post()
            .uri("/v1/payments/{id}/refunds", providerPaymentId)
            .header("X-Idempotency-Key", idempotencyKey)
            .bodyValue(payload)
            .retrieve()
            .onStatus((status) -> status.isError(), (clientResponse) -> clientResponse.bodyToMono(String.class)
                .flatMap((body) -> Mono.error(new PaymentProviderException("MercadoPago refund error: " + body))))
            .bodyToMono(MAP_TYPE)
            .block(Duration.ofMillis(properties.getRequestTimeoutMs()));

        if (response == null) {
            throw new PaymentProviderException("MercadoPago returned an empty refund response");
        }
        String refundId = stringValue(response, "id");
        String providerStatus = stringValue(response, "status");
        return new ProviderReversalResult(
            PROVIDER,
            providerPaymentId,
            refundId,
            amountValue(response, command.amount()),
            mapReversalStatus(providerStatus),
            providerStatus,
            response
        );
    }

    private Map<String, Object> createPaymentPayload(ProcessPaymentCommand command) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("transaction_amount", command.amount());
        payload.put("description", command.description());
        payload.put("external_reference", command.externalReference());
        payload.put("payment_method_id", command.paymentMethodId());

        putIfPresent(payload, "token", command.token());
        putIfPresent(payload, "issuer_id", command.issuerId());
        putIfPresent(payload, "notification_url", properties.getNotificationUrl());
        putIfPresent(payload, "statement_descriptor", properties.getStatementDescriptor());
        if (command.installments() != null) {
            payload.put("installments", command.installments());
        }
        if (command.metadata() != null && !command.metadata().isEmpty()) {
            payload.put("metadata", command.metadata());
        }

        Map<String, Object> payer = new LinkedHashMap<>();
        putIfPresent(payer, "email", command.payerEmail());
        if (!payer.isEmpty()) {
            payload.put("payer", payer);
        }
        return payload;
    }

    private ProviderPaymentResult toPaymentResult(Map<String, Object> response) {
        String providerPaymentId = stringValue(response, "id");
        String providerStatus = stringValue(response, "status");
        return new ProviderPaymentResult(
            PROVIDER,
            providerPaymentId,
            mapPaymentStatus(providerStatus),
            providerStatus,
            response
        );
    }

    private PaymentStatus mapPaymentStatus(String providerStatus) {
        if (providerStatus == null) {
            return PaymentStatus.UNKNOWN;
        }
        return switch (providerStatus) {
            case "approved", "authorized" -> PaymentStatus.APPROVED;
            case "pending", "in_process" -> PaymentStatus.PENDING;
            case "rejected" -> PaymentStatus.REJECTED;
            case "cancelled" -> PaymentStatus.CANCELLED;
            case "refunded" -> PaymentStatus.REFUNDED;
            default -> PaymentStatus.UNKNOWN;
        };
    }

    private ReversalStatus mapReversalStatus(String providerStatus) {
        if (providerStatus == null) {
            return ReversalStatus.UNKNOWN;
        }
        return switch (providerStatus) {
            case "approved", "refunded" -> ReversalStatus.APPROVED;
            case "pending", "in_process" -> ReversalStatus.PENDING;
            case "rejected", "cancelled" -> ReversalStatus.REJECTED;
            default -> ReversalStatus.UNKNOWN;
        };
    }

    private BigDecimal amountValue(Map<String, Object> response, BigDecimal fallback) {
        Object value = response.get("amount");
        if (value == null) {
            return fallback;
        }
        return new BigDecimal(value.toString());
    }

    private String stringValue(Map<String, Object> response, String key) {
        Object value = response.get(key);
        return value == null ? null : value.toString();
    }

    private void putIfPresent(Map<String, Object> payload, String key, String value) {
        if (!isBlank(value)) {
            payload.put(key, value);
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}

