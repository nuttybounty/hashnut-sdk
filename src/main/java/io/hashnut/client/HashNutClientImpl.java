package io.hashnut.client;

import io.hashnut.authentication.Authentication;
import io.hashnut.exception.SystemErrorException;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.UUID;
import java.util.regex.Pattern;

public class HashNutClientImpl implements HashNutClient {
    public static final String PRODUCTION_URL = "https://defi.hashnut.io/api/v4.0.0";
    public static final String TESTNET_URL = "https://testnet.hashnut.io/api/v4.0.0";

    /** base URL 末尾的 /api/vX.Y.Z */
    private static final Pattern API_VERSION_SUFFIX = Pattern.compile("/api/v[0-9.]+$");

    private final HttpClient httpClient;
    private final Authentication authentication;
    private final String baseUrl;
    /** v4.1 的 base URL；为 null 时由 baseUrl 推导（/api/vX.Y.Z → /api/v4.1.0） */
    private final String baseUrlV41;

    public HashNutClientImpl(String secretKey, boolean testMode) {
        this(secretKey, testMode ? TESTNET_URL : PRODUCTION_URL, HttpClient.newHttpClient());
    }

    public HashNutClientImpl(String secretKey, String baseUrl) {
        this(secretKey, baseUrl, HttpClient.newHttpClient());
    }

    public HashNutClientImpl(String secretKey, String baseUrl, HttpClient httpClient) {
        this(secretKey, baseUrl, null, httpClient);
    }

    /**
     * @param baseUrlV41 v4.1 接口地址（如 {@code https://custom.endpoint.com/api/v4.1.0}）；
     *                   传 null 则由 baseUrl 推导
     */
    public HashNutClientImpl(String secretKey, String baseUrl, String baseUrlV41, HttpClient httpClient) {
        this.baseUrl = trimTrailingSlash(baseUrl);
        this.baseUrlV41 = baseUrlV41 == null || baseUrlV41.isEmpty() ? null : trimTrailingSlash(baseUrlV41);
        this.httpClient = httpClient;
        this.authentication = new Authentication(secretKey);
    }

    @Override
    public String getBaseUrl() {
        return this.baseUrl;
    }

    @Override
    public HashNutClientResponse request(String uri, String body, boolean needSign) {
        return send(this.baseUrl, uri, body, needSign);
    }

    @Override
    public HashNutClientResponse request(String apiVersion, String uri, String body, boolean needSign) {
        if (apiVersion == null) {
            return request(uri, body, needSign);
        }
        return send(resolveBaseUrl(apiVersion), uri, body, needSign);
    }

    /** 指定版本的 base URL：v4.1 优先用显式配置，否则把 baseUrl 末尾的 /api/vX.Y.Z 换成 /api/{apiVersion}。 */
    public String resolveBaseUrl(String apiVersion) {
        if (API_VERSION_V41.equals(apiVersion) && this.baseUrlV41 != null) {
            return this.baseUrlV41;
        }
        if (!API_VERSION_SUFFIX.matcher(this.baseUrl).find()) {
            throw new SystemErrorException(
                    "cannot derive " + apiVersion + " URL from base URL " + this.baseUrl
                            + " (expected it to end with /api/vX.Y.Z); pass baseUrlV41 explicitly", null);
        }
        return API_VERSION_SUFFIX.matcher(this.baseUrl).replaceFirst("/api/" + apiVersion);
    }

    private HashNutClientResponse send(String base, String uri, String body, boolean needSign) {
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(base + uri))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json");
            if (needSign) {
                String uuid = UUID.randomUUID().toString();
                long timestamp = System.currentTimeMillis();
                String sign = this.authentication.generateHashNutSign(uuid, timestamp, body);
                builder.header("hashnut-request-uuid", uuid);
                builder.header("hashnut-request-timestamp", Long.toString(timestamp, 10));
                builder.header("hashnut-request-sign", sign);
            }
            builder.POST(HttpRequest.BodyPublishers.ofString(body));
            HttpRequest request = builder.build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            return new HashNutClientResponse(response.statusCode(), response.body());
        } catch (Exception e) {
            throw new SystemErrorException("Error making API call to HashNut", e);
        }
    }

    private static String trimTrailingSlash(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        int end = value.length();
        while (end > 0 && value.charAt(end - 1) == '/') {
            end--;
        }
        return value.substring(0, end);
    }
}
