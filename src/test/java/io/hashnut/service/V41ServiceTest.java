package io.hashnut.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.hashnut.client.HashNutClient;
import io.hashnut.client.HashNutClientImpl;
import io.hashnut.client.HashNutClientResponse;
import io.hashnut.exception.HashNutException;
import io.hashnut.model.CheckoutPageInfo;
import io.hashnut.model.HashNutNotification;
import io.hashnut.model.request.CancelOrderRequest;
import io.hashnut.model.request.CreateOrderRequest;
import io.hashnut.model.request.ListCheckoutPagesRequest;
import io.hashnut.model.request.QueryOrderRequest;
import io.hashnut.model.response.CreateOrderResponse;
import io.hashnut.model.response.ListCheckoutPagesResponse;
import org.junit.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** v4.1（定制支付页）相关的 SDK 行为。 */
public class V41ServiceTest {

    private static CreateOrderRequest.Builder baseOrder() {
        return new CreateOrderRequest.Builder()
                .withAccessKeyId("AK001")
                .withMerchantOrderId("M001")
                .withBlockChain("ETH")
                .withTokenSymbol("usdt")
                .withAmount("25.00")
                .withSplitterAddress("0xSPLITTER");
    }

    @Test
    public void createOrderV41SendsCheckoutFieldsToV41AndKeepsServerPayUrl() throws Exception {
        V41StubClient client = new V41StubClient("{\"code\":0,\"msg\":\"success\",\"data\":{\"payOrderId\":\"P001\",\"merchantOrderId\":\"M001\","
                + "\"accessSign\":\"A001\",\"payUrl\":\"https://defi.hashnut.io/checkout?payOrderId=P001\",\"checkoutPage\":\"card\"}}");
        HashNutService service = new HashNutServiceImpl(client);

        CreateOrderResponse resp = service.createOrderV41(baseOrder()
                .withCheckoutPage("card")
                .withPageParam("defaultFiat", "EUR")
                .build());

        assertThat(client.apiVersion).isEqualTo(HashNutClient.API_VERSION_V41);
        assertThat(client.uri).isEqualTo("/api/orders/create");
        assertThat(client.needSign).isTrue();
        JsonNode payload = new ObjectMapper().readTree(client.body);
        assertThat(payload.get("checkoutPage").asText()).isEqualTo("card");
        assertThat(payload.get("pageParams").get("defaultFiat").asText()).isEqualTo("EUR");
        assertThat(payload.has("payWebType")).isFalse();
        assertThat(resp.getData().getPayUrl()).isEqualTo("https://defi.hashnut.io/checkout?payOrderId=P001");
        assertThat(resp.getData().getCheckoutPage()).isEqualTo("card");
    }

    @Test
    public void createOrderV40RejectsCheckoutFieldsInsteadOfSilentlyIgnoringThem() {
        V41StubClient client = new V41StubClient("{\"code\":0}");
        HashNutService service = new HashNutServiceImpl(client);

        assertThatThrownBy(() -> service.createOrder(baseOrder().withCheckoutPage("card").build()))
                .isInstanceOf(HashNutException.class)
                .hasMessageContaining("createOrderV41");
        assertThatThrownBy(() -> service.createOrder(baseOrder().withPageParam("k", "v").build()))
                .isInstanceOf(HashNutException.class);
        assertThat(client.uri).isNull(); // 没有发出请求
    }

    @Test
    public void queryCancelAndListUseV41() throws HashNutException {
        V41StubClient client = new V41StubClient("{\"code\":0,\"msg\":\"success\",\"data\":[{\"checkoutPage\":\"card\",\"name\":\"Card\",\"isDefault\":true}]}");
        HashNutService service = new HashNutServiceImpl(client);

        ListCheckoutPagesResponse pages = service.listCheckoutPages(new ListCheckoutPagesRequest("AK001"));
        assertThat(client.apiVersion).isEqualTo(HashNutClient.API_VERSION_V41);
        assertThat(client.uri).isEqualTo("/api/checkout-pages/list");
        assertThat(client.needSign).isTrue();
        List<CheckoutPageInfo> list = pages.getData();
        assertThat(list).hasSize(1);
        assertThat(list.get(0).getCheckoutPage()).isEqualTo("card");
        assertThat(list.get(0).isDefault()).isTrue();

        // 查询订单的 data 是对象，换一个 stub
        V41StubClient orderClient = new V41StubClient("{\"code\":0,\"msg\":\"success\",\"data\":{\"payOrderId\":\"P001\",\"state\":0}}");
        HashNutService orderService = new HashNutServiceImpl(orderClient);

        orderService.queryOrderV41(new QueryOrderRequest.Builder("P001", "M001", "A001").build());
        assertThat(orderClient.apiVersion).isEqualTo(HashNutClient.API_VERSION_V41);
        assertThat(orderClient.uri).isEqualTo("/api/orders/query");
        assertThat(orderClient.needSign).isFalse();

        orderService.cancelOrderV41(new CancelOrderRequest.Builder().withPayOrderId("P001").build());
        assertThat(orderClient.uri).isEqualTo("/api/orders/cancel");
        assertThat(orderClient.needSign).isTrue();
    }

    @Test
    public void customClientWithoutV41SupportFailsWithClearError() {
        HashNutClient legacy = (uri, body, needSign) -> new HashNutClientResponse(200, "{\"code\":0}");
        HashNutService service = new HashNutServiceImpl(legacy);

        assertThatThrownBy(() -> service.createOrderV41(baseOrder().build()))
                .isInstanceOf(HashNutException.class)
                .hasMessageContaining("v4.1.0");
    }

    @Test
    public void clientImplDerivesV41BaseUrl() {
        HashNutClientImpl prod = new HashNutClientImpl("s", false);
        assertThat(prod.resolveBaseUrl(HashNutClient.API_VERSION_V41)).isEqualTo("https://defi.hashnut.io/api/v4.1.0");

        HashNutClientImpl custom = new HashNutClientImpl("s", "http://localhost:3022/api/v4.0.0/");
        assertThat(custom.resolveBaseUrl(HashNutClient.API_VERSION_V41)).isEqualTo("http://localhost:3022/api/v4.1.0");

        HashNutClientImpl explicit = new HashNutClientImpl("s", "http://gw/x", "http://gw/y/v41/", null);
        assertThat(explicit.resolveBaseUrl(HashNutClient.API_VERSION_V41)).isEqualTo("http://gw/y/v41");
    }

    @Test
    public void notificationWithoutStateParses() throws Exception {
        HashNutNotification n = new ObjectMapper().readValue(
                "{\"payOrderId\":\"P001\",\"merchantOrderId\":\"M001\",\"accessSign\":\"A001\"}", HashNutNotification.class);
        assertThat(n.getPayOrderId()).isEqualTo("P001");
        assertThat(n.getState()).isNull();
    }

    private static final class V41StubClient implements HashNutClient {
        private final String responseBody;
        private String apiVersion;
        private String uri;
        private String body;
        private boolean needSign;

        private V41StubClient(String responseBody) {
            this.responseBody = responseBody;
        }

        @Override
        public HashNutClientResponse request(String uri, String body, boolean needSign) {
            return request(null, uri, body, needSign);
        }

        @Override
        public HashNutClientResponse request(String apiVersion, String uri, String body, boolean needSign) {
            this.apiVersion = apiVersion;
            this.uri = uri;
            this.body = body;
            this.needSign = needSign;
            return new HashNutClientResponse(200, responseBody);
        }
    }
}
