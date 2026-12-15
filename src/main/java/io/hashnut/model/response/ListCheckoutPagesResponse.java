package io.hashnut.model.response;

import io.hashnut.model.CheckoutPageInfo;

import java.util.List;

public class ListCheckoutPagesResponse extends SingleResponse {
    private List<CheckoutPageInfo> data;

    public List<CheckoutPageInfo> getData() {
        return data;
    }

    public void setData(List<CheckoutPageInfo> data) {
        this.data = data;
    }
}
