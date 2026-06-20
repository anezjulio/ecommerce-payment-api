# ecommerce-payment-api

API de pagos para EasyCommerce con Spring Boot 3, Java 21 y una estructura hexagonal simple.

El servicio queda listo para:

- Procesar pagos.
- Consultar pagos por ID interno o ID del proveedor.
- Reversar pagos con reembolso total o parcial.
- Probar localmente con proveedor `mock`.
- Activar MercadoPago con variables de entorno cuando esten las credenciales.

## Arquitectura

La estructura separa el caso de uso de los adaptadores:

```text
domain/
  model/
  exception/
application/
  port/in/
  port/out/
  service/
adapter/
  in/web/
  out/mock/
  out/mercadopago/
  out/persistence/
config/
```

El dominio y el caso de uso no conocen MercadoPago. La integracion vive en `adapter/out/mercadopago`.

## Ejecutar

Requiere JDK 21.

```powershell
.\mvnw.cmd spring-boot:run
```

Perfil local:

```powershell
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=local
```

Por defecto corre en `8081`.

## Endpoints

### Procesar pago

```http
POST /api/payments
X-Idempotency-Key: 9f0f4a87-9b80-4c7b-9f56-1a9f79f2d911
Content-Type: application/json
```

```json
{
  "externalReference": "sale-1001",
  "description": "Venta EasyCommerce #1001",
  "amount": 12500,
  "currency": "ARS",
  "payerEmail": "comprador@example.com",
  "paymentMethodId": "visa",
  "token": "CARD_TOKEN",
  "installments": 1,
  "issuerId": "25",
  "metadata": {
    "saleId": "1001"
  }
}
```

### Consultar pago

```http
GET /api/payments/{paymentId}
```

`paymentId` puede ser el ID interno de EasyCommerce o el ID devuelto por el proveedor.

### Reversar pago

Reembolso total:

```http
POST /api/payments/{paymentId}/reversals
X-Idempotency-Key: 5cfb06e3-d8f1-4f57-b214-078b0f708e13
Content-Type: application/json
```

```json
{
  "reason": "Devolucion total"
}
```

Reembolso parcial:

```json
{
  "amount": 2500,
  "reason": "Devolucion parcial"
}
```

## MercadoPago

El modo MercadoPago usa:

- `POST https://api.mercadopago.com/v1/payments`
- `GET https://api.mercadopago.com/v1/payments/{id}`
- `POST https://api.mercadopago.com/v1/payments/{id}/refunds`

Headers relevantes:

- `Authorization: Bearer <MP_ACCESS_TOKEN>`
- `X-Idempotency-Key: <uuid>` en pagos y reversas.

Variables:

| Variable | Uso | Default |
| --- | --- | --- |
| `SERVER_PORT` | Puerto HTTP | `8081` |
| `PAYMENT_PROVIDER` | `mock` o `mercadopago` | `mock` |
| `MP_ACCESS_TOKEN` | Access token privado de MercadoPago | requerido con `mercadopago` |
| `MP_BASE_URL` | URL base de MercadoPago | `https://api.mercadopago.com` |
| `MP_NOTIFICATION_URL` | Webhook opcional | vacio |
| `MP_STATEMENT_DESCRIPTOR` | Descriptor opcional para tarjeta | vacio |
| `MP_REQUEST_TIMEOUT_MS` | Timeout HTTP | `10000` |
| `PAYMENT_SECURITY_ENABLED` | Activa JWT | `false` base, `true` prod |
| `JWT_ISSUER_URI` | Issuer OAuth2/JWT | requerido en `prod` |
| `CORS_ALLOWED_ORIGIN` | Origen CORS base | `http://localhost:5173` |
| `CORS_ALLOWED_ORIGINS` | Origenes CORS para prod | requerido en `prod` |

Ejecutar contra MercadoPago:

```powershell
$env:PAYMENT_PROVIDER="mercadopago"
$env:MP_ACCESS_TOKEN="APP_USR-..."
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=local
```

## Tests

```powershell
.\mvnw.cmd test
```

## Docker

```powershell
docker build -t ecommerce-payment-api .
docker run --rm -p 8081:8081 -e PAYMENT_PROVIDER=mock ecommerce-payment-api
```

Con MercadoPago:

```powershell
docker run --rm -p 8081:8081 `
  -e PAYMENT_PROVIDER=mercadopago `
  -e MP_ACCESS_TOKEN=APP_USR-... `
  ecommerce-payment-api
```
