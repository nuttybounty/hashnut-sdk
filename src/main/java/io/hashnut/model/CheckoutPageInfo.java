package io.hashnut.model;

import com.fasterxml.jackson.annotation.JsonProperty;

/** HashNut 为商户配置的支付页（v4.1，见 {@code HashNutService#listCheckoutPages}）。 */
public class CheckoutPageInfo {
    /** 下单时传给 {@code CreateOrderRequest.Builder#withCheckoutPage} 的代码 */
    private String checkoutPage;
    private String name;
    @JsonProperty("isDefault")
    private boolean isDefault;

    public String getCheckoutPage() {
        return checkoutPage;
    }

    public void setCheckoutPage(String checkoutPage) {
        this.checkoutPage = checkoutPage;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    @JsonProperty("isDefault")
    public boolean isDefault() {
        return isDefault;
    }

    @JsonProperty("isDefault")
    public void setDefault(boolean isDefault) {
        this.isDefault = isDefault;
    }
}
