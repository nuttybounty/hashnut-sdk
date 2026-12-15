package io.hashnut.service;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import io.hashnut.client.HashNutClient;
import io.hashnut.client.HashNutClientResponse;
import io.hashnut.exception.HashNutException;
import io.hashnut.model.HashNutOrder;
import io.hashnut.model.request.CancelOrderRequest;
import io.hashnut.model.request.ConfirmPaidRequest;
import io.hashnut.model.request.CreateOrderRequest;
import io.hashnut.model.request.ListCheckoutPagesRequest;
import io.hashnut.model.request.QueryChainsRequest;
import io.hashnut.model.request.QueryCoinsRequest;
import io.hashnut.model.request.QueryFiatsRequest;
import io.hashnut.model.request.QueryOrderRequest;
import io.hashnut.model.request.Request;
import io.hashnut.model.response.CreateOrderResponse;
import io.hashnut.model.response.ListCheckoutPagesResponse;
import io.hashnut.model.response.QueryChainsResponse;
import io.hashnut.model.response.QueryCoinsResponse;
import io.hashnut.model.response.QueryFiatsResponse;
import io.hashnut.model.response.QueryOrderResponse;
import io.hashnut.model.response.SingleResponse;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public class HashNutServiceImpl implements HashNutService {

    private final HashNutClient hashnutClient;
    private final ObjectMapper objectMapper;

    public HashNutServiceImpl(HashNutClient hashnutClient) {
        this(hashnutClient, defaultObjectMapper());
    }

    public HashNutServiceImpl(HashNutClient hashnutClient, ObjectMapper objectMapper) {
        this.hashnutClient = hashnutClient;
        this.objectMapper = objectMapper;
    }

    public <T> T request(Request<T> request) throws HashNutException {
        return request(request, null);
    }

    /**
     * 按指定 API 版本发请求；apiVersion 为 null 时走客户端默认 base URL（v4.0）。
     * v4.1 的 uri 与 v4.0 相同，只是 base URL 换成 /api/v4.1.0（见 {@link HashNutClient#request(String, String, String, boolean)}）。
     */
    public <T> T request(Request<T> request, String apiVersion) throws HashNutException {
        try {
            String payload = request.getPayload(objectMapper);
            HashNutClientResponse response = apiVersion == null
                    ? hashnutClient.request(request.getUri(), payload, request.needSign())
                    : hashnutClient.request(apiVersion, request.getUri(), payload, request.needSign());
            if (!response.isSuccessful()) {
                throw new HashNutException("server handle request error :" + response.getCode() + ": " + response.getBody());
            }
            return buildResponse(request.getResponseClass(), response.getBody());
        } catch (HashNutException e) {
            throw e;
        } catch (Exception e) {
            throw new HashNutException(e.getMessage());
        }
    }

    private static <T> T buildResponse(Class<T> responseClass, String response) throws HashNutException {
        ObjectMapper mapper = defaultObjectMapper();
        try {
            JsonNode root = mapper.readTree(response);
            JsonNode codeNode = root.findValue("code");
            int code = codeNode == null ? 0 : codeNode.asInt();
            JsonNode msgNode = root.findValue("msg");
            String msg = msgNode == null ? "" : msgNode.asText();
            if (code != 0) {
                throw new HashNutException("server return error response: " + msg);
            }
            return mapper.convertValue(root, responseClass);
        } catch (HashNutException e) {
            throw e;
        } catch (Exception e) {
            throw new HashNutException(e.getMessage());
        }
    }

    private static ObjectMapper defaultObjectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.setSerializationInclusion(JsonInclude.Include.NON_NULL);
        mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        mapper.disable(SerializationFeature.FAIL_ON_EMPTY_BEANS);
        return mapper;
    }

    @Override
    public CreateOrderResponse createOrder(CreateOrderRequest request) throws HashNutException {
        // v4.0 会静默忽略这两个字段，商户以为指定了页面、实际进了默认页，这里直接拒绝
        if (request != null && (request.getCheckoutPage() != null || request.getPageParams() != null)) {
            throw new HashNutException("checkoutPage / pageParams are only supported by createOrderV41");
        }
        CreateOrderResponse response = request(request);
        fillPayUrl(response);
        return response;
    }

    /** v4.1 下单。服务端总是返回 payUrl（/checkout 页），不做 /pay 兜底拼接。 */
    @Override
    public CreateOrderResponse createOrderV41(CreateOrderRequest request) throws HashNutException {
        return request(request, HashNutClient.API_VERSION_V41);
    }

    @Override
    public QueryOrderResponse queryOrderV41(QueryOrderRequest request) throws HashNutException {
        return request(request, HashNutClient.API_VERSION_V41);
    }

    @Override
    public SingleResponse cancelOrderV41(CancelOrderRequest request) throws HashNutException {
        return request(request, HashNutClient.API_VERSION_V41);
    }

    @Override
    public ListCheckoutPagesResponse listCheckoutPages(ListCheckoutPagesRequest request) throws HashNutException {
        return request(request, HashNutClient.API_VERSION_V41);
    }

    /**
     * 后端从 v4 起不再返回 payUrl，改由调用方自己拼。这里在 SDK 里补上，
     * 和 Go SDK 的 buildPayURL 保持一致，商户拿到的 order.getPayUrl() 依旧可用。
     *
     * <p>只在 payUrl 为空时填充：万一后端以后又开始返回，服务端的值优先。
     */
    private void fillPayUrl(CreateOrderResponse response) {
        if (response == null || response.getData() == null) {
            return;
        }
        HashNutOrder order = response.getData();
        if (order.getPayUrl() != null && !order.getPayUrl().isEmpty()) {
            return;
        }
        if (order.getPayOrderId() == null || order.getPayOrderId().isEmpty()) {
            return;
        }
        String payUrl = buildPayUrl(order);
        if (payUrl != null) {
            order.setPayUrl(payUrl);
        }
    }

    /**
     * 由 API base URL 换算支付页地址：
     * {@code https://defi.hashnut.io/api/v4.0.0} → {@code https://defi.hashnut.io/pay}
     *
     * <p>拿不到 base URL（自定义 HashNutClient 没覆写 getBaseUrl）时返回 null，调用方跳过填充。
     *
     * <p>各参数都做了 URL 编码：merchantOrderId 是商户自己给的，可能含空格或 {@code &}，
     * 直接拼进 query string 会把 URL 拼坏。
     */
    private String buildPayUrl(HashNutOrder order) {
        String apiBase = hashnutClient.getBaseUrl();
        if (apiBase == null || apiBase.isEmpty()) {
            return null;
        }
        String payBase = apiBase.replaceFirst("/api/v[0-9.]+$", "") + "/pay";
        return payBase
                + "?payOrderId=" + encode(order.getPayOrderId())
                + "&merchantOrderId=" + encode(order.getMerchantOrderId())
                + "&accessSign=" + encode(order.getAccessSign())
                + "&blockChain=" + encode(order.getBlockChain())
                + "&payApiVersion=4";
    }

    private static String encode(String value) {
        if (value == null) {
            return "";
        }
        try {
            return URLEncoder.encode(value, StandardCharsets.UTF_8.name());
        } catch (UnsupportedEncodingException e) {
            // UTF-8 是 JVM 必须支持的字符集，走不到这里
            return value;
        }
    }

    @Override
    public QueryOrderResponse queryOrder(QueryOrderRequest request) throws HashNutException {
        return request(request);
    }

    @Override
    public SingleResponse confirmPaid(ConfirmPaidRequest request) throws HashNutException {
        return request(request);
    }

    @Override
    public SingleResponse cancelOrder(CancelOrderRequest request) throws HashNutException {
        return request(request);
    }

    @Override
    public QueryChainsResponse queryAllChainInfo(QueryChainsRequest request) throws HashNutException {
        return request(request);
    }

    @Override
    public QueryCoinsResponse queryAllCoinInfo(QueryCoinsRequest request) throws HashNutException {
        return request(request);
    }

    @Override
    public QueryFiatsResponse queryAllFiatInfo(QueryFiatsRequest request) throws HashNutException {
        return request(request);
    }
}
