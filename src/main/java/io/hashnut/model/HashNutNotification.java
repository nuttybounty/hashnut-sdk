package io.hashnut.model;

/**
 * HashNut POST 到商户 notifyUrl 的通知体。
 *
 * <p>验签：{@code base64(HMAC-SHA256(secretKey, uuid + timestamp + 原始请求体))}，三个值分别来自请求头
 * {@code hashnut-webhook-uuid}、{@code hashnut-webhook-timestamp}、{@code hashnut-webhook-sign}
 * （注意不是调用 API 时用的 {@code hashnut-request-*}）。必须用原始请求体计算，不要反序列化后再序列化。
 *
 * <p><b>v4.1 订单（{@code createOrderV41} 创建）的通知不带 state</b>：只有 payOrderId、merchantOrderId、accessSign，
 * {@link #getState()} 为 null。收到后必须调用 {@code queryOrderV41} 取当前状态，处理完再回复 {@code success}。
 * v4.0 订单的通知仍带 state。
 *
 * <p>查询暂时失败时请返回 HTTP 5xx，HashNut 会按间隔重试；返回 HTTP 200 但内容不是 {@code success}
 * 会被判为终态失败、不再重试。
 */
public class HashNutNotification {
    private String payOrderId;
    private String merchantOrderId;
    private String accessSign;
    /** 仅 v4.0 订单有；v4.1 订单为 null */
    private Integer state;

    public String getPayOrderId() {
        return payOrderId;
    }

    public void setPayOrderId(String payOrderId) {
        this.payOrderId = payOrderId;
    }

    public String getMerchantOrderId() {
        return merchantOrderId;
    }

    public void setMerchantOrderId(String merchantOrderId) {
        this.merchantOrderId = merchantOrderId;
    }

    public String getAccessSign() {
        return accessSign;
    }

    public void setAccessSign(String accessSign) {
        this.accessSign = accessSign;
    }

    public Integer getState() {
        return state;
    }

    public void setState(Integer state) {
        this.state = state;
    }
}
