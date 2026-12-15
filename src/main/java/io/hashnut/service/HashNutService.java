package io.hashnut.service;

import io.hashnut.exception.HashNutException;
import io.hashnut.model.request.CancelOrderRequest;
import io.hashnut.model.request.ConfirmPaidRequest;
import io.hashnut.model.request.CreateOrderRequest;
import io.hashnut.model.request.ListCheckoutPagesRequest;
import io.hashnut.model.response.ListCheckoutPagesResponse;
import io.hashnut.model.request.QueryChainsRequest;
import io.hashnut.model.request.QueryCoinsRequest;
import io.hashnut.model.request.QueryFiatsRequest;
import io.hashnut.model.request.QueryOrderRequest;
import io.hashnut.model.response.CreateOrderResponse;
import io.hashnut.model.response.QueryChainsResponse;
import io.hashnut.model.response.QueryCoinsResponse;
import io.hashnut.model.response.QueryFiatsResponse;
import io.hashnut.model.response.QueryOrderResponse;
import io.hashnut.model.response.SingleResponse;

public interface HashNutService {
    /**
     * v4.0 下单。新接入推荐用 {@link #createOrderV41}。
     * 请求里设置了 checkoutPage / pageParams 时直接抛 {@link HashNutException}（v4.0 会忽略它们）。
     */
    CreateOrderResponse createOrder(CreateOrderRequest request) throws HashNutException;

    /**
     * v4.1 下单：支持 checkoutPage / pageParams，响应一定带 payUrl（指向 HashNut /checkout 页）和 checkoutPage。
     * 该订单的通知不带 state（见 {@link io.hashnut.model.HashNutNotification}），收到后请用 {@link #queryOrderV41} 查询。
     */
    CreateOrderResponse createOrderV41(CreateOrderRequest request) throws HashNutException;

    /** v4.1 查询订单，参数与结果同 {@link #queryOrder}；v4.1 订单的 payUrl 指向 /checkout 页。 */
    QueryOrderResponse queryOrderV41(QueryOrderRequest request) throws HashNutException;

    /** v4.1 取消订单，行为同 {@link #cancelOrder}。 */
    SingleResponse cancelOrderV41(CancelOrderRequest request) throws HashNutException;

    /** v4.1 查询商户可用的支付页代码（由 HashNut 按需配置）。 */
    ListCheckoutPagesResponse listCheckoutPages(ListCheckoutPagesRequest request) throws HashNutException;

    QueryOrderResponse queryOrder(QueryOrderRequest request) throws HashNutException;
    SingleResponse confirmPaid(ConfirmPaidRequest request) throws HashNutException;
    SingleResponse cancelOrder(CancelOrderRequest request) throws HashNutException;
    QueryChainsResponse queryAllChainInfo(QueryChainsRequest request) throws HashNutException;
    QueryCoinsResponse queryAllCoinInfo(QueryCoinsRequest request) throws HashNutException;
    QueryFiatsResponse queryAllFiatInfo(QueryFiatsRequest request) throws HashNutException;
}
