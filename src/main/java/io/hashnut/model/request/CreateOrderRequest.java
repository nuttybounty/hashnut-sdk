package io.hashnut.model.request;

import io.hashnut.model.response.CreateOrderResponse;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class CreateOrderRequest extends PostRequest<CreateOrderResponse> {
    private final String accessKeyId;
    private final String merchantOrderId;
    private final String merchantChannel;
    private final String blockChain;
    private final String tokenSymbol;
    private final String amount;
    private final String splitterAddress;
    private final String subject;
    private final String remark;
    private final String param1;
    private final String param2;
    private final String callbackUrl;
    private final String extra;
    private final Long expireDuration;
    private final Integer payWebType;
    private final String checkoutPage;
    private final Map<String, String> pageParams;

    private CreateOrderRequest(Builder builder) {
        this.accessKeyId = builder.accessKeyId;
        this.merchantOrderId = builder.merchantOrderId;
        this.merchantChannel = builder.merchantChannel;
        this.blockChain = builder.blockChain;
        this.tokenSymbol = builder.tokenSymbol;
        this.amount = builder.amount;
        this.splitterAddress = builder.splitterAddress;
        this.subject = builder.subject;
        this.remark = builder.remark;
        this.param1 = builder.param1;
        this.param2 = builder.param2;
        this.callbackUrl = builder.callbackUrl;
        this.extra = builder.extra;
        this.expireDuration = builder.expireDuration;
        this.payWebType = builder.payWebType;
        this.checkoutPage = builder.checkoutPage;
        this.pageParams = builder.pageParams == null || builder.pageParams.isEmpty()
                ? null
                : Collections.unmodifiableMap(new LinkedHashMap<>(builder.pageParams));
    }

    public String getAccessKeyId() {
        return accessKeyId;
    }

    public String getMerchantOrderId() {
        return merchantOrderId;
    }

    public String getMerchantChannel() {
        return merchantChannel;
    }

    public String getBlockChain() {
        return blockChain;
    }

    public String getTokenSymbol() {
        return tokenSymbol;
    }

    public String getAmount() {
        return amount;
    }

    public String getSplitterAddress() {
        return splitterAddress;
    }

    public String getSubject() {
        return subject;
    }

    public String getRemark() {
        return remark;
    }

    public String getParam1() {
        return param1;
    }

    public String getParam2() {
        return param2;
    }

    public String getCallbackUrl() {
        return callbackUrl;
    }

    public String getExtra() {
        return extra;
    }

    public Long getExpireDuration() {
        return expireDuration;
    }

    /** @deprecated 已无意义，服务端（v4.0 与 v4.1）都会忽略，后续版本移除。 */
    @Deprecated
    public Integer getPayWebType() {
        return payWebType;
    }

    /** v4.1：支付页代码，仅 {@code HashNutService#createOrderV41} 生效。 */
    public String getCheckoutPage() {
        return checkoutPage;
    }

    /** v4.1：模板展示参数，仅 {@code HashNutService#createOrderV41} 生效；未设置时为 null。 */
    public Map<String, String> getPageParams() {
        return pageParams;
    }

    @Override
    public boolean needSign() {
        return true;
    }

    @Override
    public String getUri() {
        return "/api/orders/create";
    }

    @Override
    public Class<CreateOrderResponse> getResponseClass() {
        return CreateOrderResponse.class;
    }

    public static class Builder {
        private String accessKeyId;
        private String merchantOrderId;
        private String merchantChannel;
        private String blockChain;
        private String tokenSymbol;
        private String amount;
        private String splitterAddress;
        private String subject;
        private String remark;
        private String param1;
        private String param2;
        private String callbackUrl;
        private String extra;
        private Long expireDuration;
        private Integer payWebType;
        private String checkoutPage;
        private Map<String, String> pageParams;

        public Builder withAccessKeyId(String accessKeyId) {
            this.accessKeyId = accessKeyId;
            return this;
        }

        public Builder withMerchantOrderId(String merchantOrderId) {
            this.merchantOrderId = merchantOrderId;
            return this;
        }

        public Builder withMerchantChannel(String merchantChannel) {
            this.merchantChannel = merchantChannel;
            return this;
        }

        public Builder withBlockChain(String blockChain) {
            this.blockChain = blockChain;
            return this;
        }

        public Builder withTokenSymbol(String tokenSymbol) {
            this.tokenSymbol = tokenSymbol;
            return this;
        }

        public Builder withAmount(String amount) {
            this.amount = amount;
            return this;
        }

        public Builder withAmount(BigDecimal amount) {
            this.amount = amount == null ? null : amount.toPlainString();
            return this;
        }

        public Builder withSplitterAddress(String splitterAddress) {
            this.splitterAddress = splitterAddress;
            return this;
        }

        public Builder withSubject(String subject) {
            this.subject = subject;
            return this;
        }

        public Builder withRemark(String remark) {
            this.remark = remark;
            return this;
        }

        public Builder withParam1(String param1) {
            this.param1 = param1;
            return this;
        }

        public Builder withParam2(String param2) {
            this.param2 = param2;
            return this;
        }

        public Builder withCallbackUrl(String callbackUrl) {
            this.callbackUrl = callbackUrl;
            return this;
        }

        public Builder withExtra(String extra) {
            this.extra = extra;
            return this;
        }

        public Builder withExpireDuration(Long expireDuration) {
            this.expireDuration = expireDuration;
            return this;
        }

        /** @deprecated 已无意义，服务端会忽略。 */
        @Deprecated
        public Builder withPayWebType(Integer payWebType) {
            this.payWebType = payWebType;
            return this;
        }

        /**
         * v4.1：指定支付页代码（需用 {@code createOrderV41} 下单）。不传则用商户默认页面，再无则用 HashNut 内置页面；
         * 代码不存在或已停用时服务端报错，不会回落到默认页面。
         */
        public Builder withCheckoutPage(String checkoutPage) {
            this.checkoutPage = checkoutPage;
            return this;
        }

        /**
         * v4.1：模板展示参数（需用 {@code createOrderV41} 下单）。最多 20 个键，键名 ^[A-Za-z][A-Za-z0-9_]{0,31}$，
         * 单个值不超过 512 字符，总长不超过 4KB。付款人能看到，不要放敏感信息。
         */
        public Builder withPageParams(Map<String, String> pageParams) {
            this.pageParams = pageParams == null ? null : new LinkedHashMap<>(pageParams);
            return this;
        }

        /** v4.1：追加一个模板展示参数，规则同 {@link #withPageParams(Map)}。 */
        public Builder withPageParam(String key, String value) {
            if (this.pageParams == null) {
                this.pageParams = new LinkedHashMap<>();
            }
            this.pageParams.put(key, value);
            return this;
        }

        public CreateOrderRequest build() {
            return new CreateOrderRequest(this);
        }
    }
}
