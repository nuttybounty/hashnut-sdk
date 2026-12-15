# HashNut Java SDK

Java SDK for integrating with the HashNut Payment API V4.

## Maven

```xml
<dependency>
    <groupId>io.hashnut</groupId>
    <artifactId>io-hashnut-web3-sdk</artifactId>
    <version>4.1.0</version>
</dependency>
```

## Quick Start

```java
import io.hashnut.client.HashNutClient;
import io.hashnut.client.HashNutClientImpl;
import io.hashnut.model.HashNutOrder;
import io.hashnut.model.request.CreateOrderRequest;
import io.hashnut.model.response.CreateOrderResponse;
import io.hashnut.service.HashNutService;
import io.hashnut.service.HashNutServiceImpl;

public class Main {
    public static void main(String[] args) throws Exception {
        HashNutClient client = new HashNutClientImpl("your-secret-key", true);
        HashNutService service = new HashNutServiceImpl(client);

        CreateOrderResponse response = service.createOrder(new CreateOrderRequest.Builder()
                .withAccessKeyId("your-access-key-id")
                .withMerchantOrderId("order-001")
                .withMerchantChannel("default")
                .withBlockChain("TRON")
                .withTokenSymbol("usdt")
                .withAmount("10.00")
                .withSplitterAddress("your-v4-split-wallet-address")
                .withExpireDuration(600L)
                .withCallbackUrl("https://example.com/callback")
                .build());

        HashNutOrder order = response.getData();
        System.out.println(order.getPayOrderId());
        System.out.println(order.getReceiptAddress());
        System.out.println(order.getAccessSign());
    }
}
```

## Client

```java
HashNutClient testnetClient = new HashNutClientImpl(secretKey, true);
HashNutClient productionClient = new HashNutClientImpl(secretKey, false);
HashNutClient customClient = new HashNutClientImpl(secretKey, "https://custom.example.com/api/v4.0.0");
```

## APIs

### Create Order

```java
CreateOrderResponse response = service.createOrder(new CreateOrderRequest.Builder()
        .withAccessKeyId("your-access-key-id")
        .withMerchantOrderId("order-001")
        .withBlockChain("TRON")
        .withTokenSymbol("usdt")
        .withAmount("10.00")
        .withSplitterAddress("your-v4-split-wallet-address")
        .build());
```

This request is signed with the HMAC request headers.

### Query Order

```java
service.queryOrder(new QueryOrderRequest.Builder()
        .withPayOrderId("01ABC...")
        .withMerchantOrderId("order-001")
        .withAccessSign("access-sign-from-create-order")
        .build());
```

### Confirm Paid

```java
service.confirmPaid(new ConfirmPaidRequest.Builder()
        .withPayOrderId("01ABC...")
        .withMerchantOrderId("order-001")
        .withAccessSign("access-sign-from-create-order")
        .withPayTxId("blockchain-transaction-hash")
        .build());
```

### Cancel Order

```java
service.cancelOrder(new CancelOrderRequest.Builder()
        .withPayOrderId("01ABC...")
        .build());
```

This request is signed with the HMAC request headers.

### Query Chains And Coins

```java
service.queryAllChainInfo(new QueryChainsRequest.Builder().build());
service.queryAllCoinInfo(new QueryCoinsRequest.Builder().build());
```

## v4.1 APIs (recommended for new integrations)

v4.1 adds **custom checkout pages**. Each v4.1 method mirrors a v4.0 one; the v4.1 base URL is derived from the
client base URL (`/api/v4.0.0` → `/api/v4.1.0`), or pass it explicitly:
`new HashNutClientImpl(secretKey, baseUrl, baseUrlV41, httpClient)`.

| Method | Endpoint | Notes |
|--------|----------|-------|
| `createOrderV41` | `POST /v4.1.0/api/orders/create` | Accepts `withCheckoutPage` / `withPageParams`; response **always** has `payUrl` (the `/checkout` page) and `checkoutPage` |
| `queryOrderV41` | `POST /v4.1.0/api/orders/query` | Same as `queryOrder` |
| `cancelOrderV41` | `POST /v4.1.0/api/orders/cancel` | Same as `cancelOrder` |
| `listCheckoutPages` | `POST /v4.1.0/api/checkout-pages/list` | Your enabled checkout page codes |

```java
CreateOrderResponse resp = service.createOrderV41(new CreateOrderRequest.Builder()
        .withAccessKeyId("your-access-key-id")
        .withMerchantOrderId("order-002")
        .withBlockChain("ETH")
        .withTokenSymbol("usdt")
        .withAmount("25.00")
        .withSplitterAddress("0xYourSplitterAddress")
        .withCheckoutPage("card")            // optional; default page if omitted
        .withPageParam("defaultFiat", "EUR") // optional; visible to the payer
        .build());
// redirect the payer to resp.getData().getPayUrl()
```

- An unknown or disabled checkout page is rejected — it never falls back to the default page.
- `createOrder` (v4.0) throws `HashNutException` if `checkoutPage` / `pageParams` is set, instead of silently ignoring them.
- `withPayWebType` is deprecated and ignored by the server.
- Custom `HashNutClient` implementations must override `request(apiVersion, uri, body, needSign)` to call v4.1.
- **Notifications for v4.1 orders carry no `state`** (only `payOrderId`, `merchantOrderId`, `accessSign`; see `HashNutNotification`).
  Verify the signature, call `queryOrderV41`, act on the queried state, then reply `success`.
  If the query fails temporarily, reply with HTTP 5xx so HashNut retries — an HTTP 200 whose body is not `success` is treated as a final failure.

## Signing

Signed requests automatically include:

| Header | Description |
| --- | --- |
| `hashnut-request-uuid` | Unique request ID |
| `hashnut-request-timestamp` | Unix millisecond timestamp |
| `hashnut-request-sign` | `Base64(HMAC-SHA256(secretKey, uuid + timestamp + body))` |

In V4, `createOrder` and `cancelOrder` use request-header signing. `queryOrder` and `confirmPaid` use the order `accessSign`.

## Environments

| Environment | Base URL |
| --- | --- |
| Production | `https://defi.hashnut.io/api/v4.0.0` |
| Testnet | `https://testnet.hashnut.io/api/v4.0.0` |
