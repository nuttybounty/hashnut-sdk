package io.hashnut.client;

public interface HashNutClient {
    /** 新接入推荐的 API 版本：支持定制支付页（见 {@code HashNutService#createOrderV41}）。 */
    String API_VERSION_V41 = "v4.1.0";

    HashNutClientResponse request(String uri, String body, boolean needSign);

    /**
     * 按指定 API 版本发请求，{@code apiVersion} 为 null 时等同于 {@link #request(String, String, boolean)}。
     *
     * <p>给了 default 实现，是为了不破坏已有的自定义 HashNutClient 实现：它们不改代码也能继续编译，
     * 只是调用 v4.1 接口时会抛 {@link UnsupportedOperationException}。需要 v4.1 时请覆写本方法。
     */
    default HashNutClientResponse request(String apiVersion, String uri, String body, boolean needSign) {
        if (apiVersion == null) {
            return request(uri, body, needSign);
        }
        throw new UnsupportedOperationException(
                "this HashNutClient does not support API version " + apiVersion
                        + "; override request(apiVersion, uri, body, needSign) or use HashNutClientImpl");
    }

    /**
     * 当前使用的 API base URL，例如 {@code https://defi.hashnut.io/api/v4.0.0}。
     *
     * <p>SDK 用它换算支付页地址（见 {@code HashNutServiceImpl#buildPayUrl}）。
     * 这里给了 default 实现返回 {@code null}，是为了不破坏已有的自定义 HashNutClient
     * 实现——它们不改一行代码也能继续编译；代价是这种实现拿不到 payUrl，
     * SDK 会跳过填充，其余行为不变。
     */
    default String getBaseUrl() {
        return null;
    }
}
