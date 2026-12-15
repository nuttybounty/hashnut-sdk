package io.hashnut.model.request;

import io.hashnut.model.response.ListCheckoutPagesResponse;

/** 查询商户可用的支付页（v4.1，签名请求）。用 {@code HashNutService#listCheckoutPages} 调用。 */
public class ListCheckoutPagesRequest extends PostRequest<ListCheckoutPagesResponse> {
    private final String accessKeyId;

    public ListCheckoutPagesRequest(String accessKeyId) {
        this.accessKeyId = accessKeyId;
    }

    public String getAccessKeyId() {
        return accessKeyId;
    }

    @Override
    public boolean needSign() {
        return true;
    }

    @Override
    public String getUri() {
        return "/api/checkout-pages/list";
    }

    @Override
    public Class<ListCheckoutPagesResponse> getResponseClass() {
        return ListCheckoutPagesResponse.class;
    }
}
