package com.easycommerce.payment;

import java.math.BigDecimal;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
class EcommercePaymentApiApplicationTests {

    @Autowired
    private WebTestClient webTestClient;

    @Test
    void processesAndReversesMockPayment() {
        Map<String, Object> paymentRequest = Map.of(
            "externalReference", "sale-test-1",
            "description", "Venta test",
            "amount", BigDecimal.valueOf(1000),
            "currency", "ARS",
            "payerEmail", "buyer@example.com",
            "paymentMethodId", "visa",
            "installments", 1
        );

        Map<?, ?> payment = webTestClient.post()
            .uri("/api/payments")
            .header("X-Idempotency-Key", "test-payment-key")
            .bodyValue(paymentRequest)
            .exchange()
            .expectStatus().isCreated()
            .expectBody(Map.class)
            .returnResult()
            .getResponseBody();

        String paymentId = payment.get("id").toString();

        webTestClient.get()
            .uri("/api/payments/{paymentId}", paymentId)
            .exchange()
            .expectStatus().isOk()
            .expectBody()
            .jsonPath("$.provider").isEqualTo("mock")
            .jsonPath("$.status").isEqualTo("APPROVED");

        webTestClient.post()
            .uri("/api/payments/{paymentId}/reversals", paymentId)
            .header("X-Idempotency-Key", "test-reversal-key")
            .bodyValue(Map.of("reason", "Test reversal"))
            .exchange()
            .expectStatus().isCreated()
            .expectBody()
            .jsonPath("$.provider").isEqualTo("mock")
            .jsonPath("$.status").isEqualTo("APPROVED");
    }
}
