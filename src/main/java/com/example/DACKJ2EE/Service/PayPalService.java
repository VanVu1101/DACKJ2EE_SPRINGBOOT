package com.example.DACKJ2EE.Service;

import com.example.DACKJ2EE.Model.Order;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@Slf4j
public class PayPalService {

    public record CreateOrderResult(String approvalUrl, String paypalOrderId) {}

    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .build();

    @Value("${paypal.client-id:}")
    private String clientId;

    @Value("${paypal.client-secret:}")
    private String clientSecret;

    @Value("${paypal.base-url:https://api-m.sandbox.paypal.com}")
    private String baseUrl;

    @Value("${paypal.return-url:http://localhost:8080/payment/paypal/success}")
    private String returnUrl;

    @Value("${paypal.cancel-url:http://localhost:8080/payment/paypal/cancel}")
    private String cancelUrl;

    @Value("${paypal.currency:USD}")
    private String currency;

    @Value("${paypal.vnd-to-usd-rate:25000}")
    private BigDecimal vndToUsdRate;

    public boolean isConfigured() {
        return !sanitizeCredential(clientId).isBlank() && !sanitizeCredential(clientSecret).isBlank();
    }

    public CreateOrderResult createApprovalUrl(Order order) {
        ensureConfigured();
        try {
            String accessToken = fetchAccessToken();
            String payload = buildCreateOrderPayload(order);

            HttpRequest request = HttpRequest.newBuilder()
                    .timeout(Duration.ofSeconds(20))
                    .uri(URI.create(normalizeBaseUrl() + "/v2/checkout/orders"))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + accessToken)
                    .POST(HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            ensureSuccess(response, "Tao don thanh toan PayPal");

            String paypalOrderId = extractJsonValue(response.body(), "id");
            String approvalUrl = extractApprovalUrl(response.body());
            if (approvalUrl == null || approvalUrl.isBlank() || paypalOrderId == null || paypalOrderId.isBlank()) {
                log.error("PayPal create order response missing approvalUrl/paypalOrderId. body={}", response.body());
                throw new IllegalStateException("Phan hoi PayPal khong day du approvalUrl/paypalOrderId.");
            }
            return new CreateOrderResult(approvalUrl, paypalOrderId);
        } catch (HttpTimeoutException e) {
            log.error("PayPal create order timeout. baseUrl={} orderId={}", normalizeBaseUrl(), order != null ? order.getId() : null, e);
            throw new IllegalStateException("Timeout khi ket noi PayPal. Vui long kiem tra mang hoac thu lai sau.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("PayPal create order interrupted. baseUrl={} orderId={}", normalizeBaseUrl(), order != null ? order.getId() : null, e);
            throw new IllegalStateException("Bi ngan khi tao giao dich PayPal.", e);
        } catch (IOException e) {
            log.error("PayPal create order IO error. baseUrl={} orderId={}", normalizeBaseUrl(), order != null ? order.getId() : null, e);
            throw new IllegalStateException("Loi mang khi ket noi den PayPal.", e);
        }
    }

    public void captureOrder(String paypalOrderId) {
        ensureConfigured();
        if (paypalOrderId == null || paypalOrderId.isBlank()) {
            throw new IllegalArgumentException("Ma don PayPal khong hop le.");
        }

        try {
            String accessToken = fetchAccessToken();
            HttpRequest request = HttpRequest.newBuilder()
                    .timeout(Duration.ofSeconds(20))
                    .uri(URI.create(normalizeBaseUrl() + "/v2/checkout/orders/" + encodePath(paypalOrderId) + "/capture"))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + accessToken)
                    .POST(HttpRequest.BodyPublishers.noBody())
                    .build();

            HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            ensureSuccess(response, "Xac nhan thanh toan PayPal");
        } catch (HttpTimeoutException e) {
            log.error("PayPal capture timeout. baseUrl={} paypalOrderId={}", normalizeBaseUrl(), paypalOrderId, e);
            throw new IllegalStateException("Timeout khi xac nhan thanh toan PayPal.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("PayPal capture interrupted. baseUrl={} paypalOrderId={}", normalizeBaseUrl(), paypalOrderId, e);
            throw new IllegalStateException("Bi ngan khi xac nhan thanh toan PayPal.", e);
        } catch (IOException e) {
            log.error("PayPal capture IO error. baseUrl={} paypalOrderId={}", normalizeBaseUrl(), paypalOrderId, e);
            throw new IllegalStateException("Loi mang khi ket noi den PayPal.", e);
        }
    }

    private void ensureConfigured() {
        String sanitizedClientId = sanitizeCredential(clientId);
        String sanitizedClientSecret = sanitizeCredential(clientSecret);

        if (sanitizedClientId.isBlank() || sanitizedClientSecret.isBlank()) {
            log.error("PayPal is not configured. clientIdPresent={} clientSecretPresent={}",
                    !sanitizedClientId.isBlank(),
                    !sanitizedClientSecret.isBlank());
            throw new IllegalStateException("Chua cau hinh PayPal client-id/client-secret.");
        }
    }

    private String fetchAccessToken() throws IOException, InterruptedException {
        String sanitizedClientId = sanitizeCredential(clientId);
        String sanitizedClientSecret = sanitizeCredential(clientSecret);

        String auth = Base64.getEncoder().encodeToString((sanitizedClientId + ":" + sanitizedClientSecret).getBytes(StandardCharsets.UTF_8));
        HttpRequest request = HttpRequest.newBuilder()
                .timeout(Duration.ofSeconds(20))
                .uri(URI.create(normalizeBaseUrl() + "/v1/oauth2/token"))
                .header("Authorization", "Basic " + auth)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString("grant_type=client_credentials", StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        ensureSuccess(response, "Lay access token PayPal");

        String accessToken = extractJsonValue(response.body(), "access_token");
        if (accessToken == null || accessToken.isBlank()) {
            log.error("PayPal access token response missing access_token. body={}", response.body());
            throw new IllegalStateException("Khong lay duoc access token tu PayPal.");
        }
        return accessToken;
    }

    private String buildCreateOrderPayload(Order order) {
        BigDecimal value = convertToPaypalAmount(order.getTotal());
        String orderRef = order.getId() == null ? "order" : order.getId().toString();
        String successUrl = appendQueryParam(returnUrl, "orderId", orderRef);
        String cancelUrlValue = appendQueryParam(cancelUrl, "orderId", orderRef);

        return "{" +
                "\"intent\":\"CAPTURE\"," +
                "\"purchase_units\":[{" +
                    "\"reference_id\":\"" + escapeJson(orderRef) + "\"," +
                    "\"custom_id\":\"" + escapeJson(orderRef) + "\"," +
                    "\"description\":\"Don hang Fashion Shop #" + escapeJson(orderRef) + "\"," +
                    "\"amount\":{" +
                        "\"currency_code\":\"" + escapeJson(currency) + "\"," +
                        "\"value\":\"" + value.toPlainString() + "\"" +
                    "}" +
                "}]," +
                "\"application_context\":{" +
                    "\"return_url\":\"" + escapeJson(successUrl) + "\"," +
                    "\"cancel_url\":\"" + escapeJson(cancelUrlValue) + "\"" +
                "}" +
                "}";
    }

    private BigDecimal convertToPaypalAmount(double amountVnd) {
        BigDecimal source = BigDecimal.valueOf(Math.max(0, amountVnd));
        BigDecimal divisor = (vndToUsdRate == null || vndToUsdRate.compareTo(BigDecimal.ZERO) <= 0)
                ? BigDecimal.valueOf(25000)
                : vndToUsdRate;
        BigDecimal converted = source.divide(divisor, 2, RoundingMode.HALF_UP);
        return converted.compareTo(BigDecimal.ZERO) <= 0 ? BigDecimal.ONE.setScale(2, RoundingMode.HALF_UP) : converted;
    }

    private String appendQueryParam(String url, String name, String value) {
        String separator = url.contains("?") ? "&" : "?";
        return url + separator + encodeQuery(name == null ? "" : name) + "=" + encodeQuery(value == null ? "" : value);
    }

    private String normalizeBaseUrl() {
        String normalized = (baseUrl == null || baseUrl.isBlank())
                ? "https://api-m.sandbox.paypal.com"
                : baseUrl.trim();
        return normalized.replaceAll("/+$", "");
    }

    private String sanitizeCredential(String value) {
        if (value == null) {
            return "";
        }
        // Remove all whitespace so pasted credentials split by spaces/newlines still work.
        return value.replaceAll("\\s+", "");
    }

    private String encodePath(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private String encodeQuery(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private void ensureSuccess(HttpResponse<String> response, String action) {
        if (response == null) {
            throw new IllegalStateException(action + " khong tra ve du lieu.");
        }

        int status = response.statusCode();
        if (status < 200 || status >= 300) {
            String body = response.body();
            if (status == 401) {
                log.error("PayPal 401 Unauthorized during {}. baseUrl={} body={}", action, normalizeBaseUrl(), body);
                throw new IllegalStateException("401 PayPal: sai client id/secret hoac chua dung sandbox/live.");
            }
            if (status == 403) {
                log.error("PayPal 403 Forbidden during {}. baseUrl={} body={}", action, normalizeBaseUrl(), body);
                throw new IllegalStateException("403 PayPal: sai quyen truy cap hoac app chua duoc cap quyen.");
            }
            if (status >= 500) {
                log.error("PayPal server error during {}. status={} baseUrl={} body={}", action, status, normalizeBaseUrl(), body);
                throw new IllegalStateException("PayPal dang gap loi may chu (HTTP " + status + "). Thu lai sau.");
            }
            log.error("PayPal HTTP error during {}. status={} baseUrl={} body={}", action, status, normalizeBaseUrl(), body);
            throw new IllegalStateException("PayPal tra loi HTTP " + status + ": " + body);
        }
    }

    private String extractApprovalUrl(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }

        Pattern firstPattern = Pattern.compile("\\{[^\\{\\}]*\"rel\"\\s*:\\s*\"approve\"[^\\{\\}]*\"href\"\\s*:\\s*\"([^\"]+)\"[^\\{\\}]*\\}");
        Matcher firstMatcher = firstPattern.matcher(json);
        if (firstMatcher.find()) {
            return firstMatcher.group(1);
        }

        Pattern secondPattern = Pattern.compile("\\{[^\\{\\}]*\"href\"\\s*:\\s*\"([^\"]+)\"[^\\{\\}]*\"rel\"\\s*:\\s*\"approve\"[^\\{\\}]*\\}");
        Matcher secondMatcher = secondPattern.matcher(json);
        if (secondMatcher.find()) {
            return secondMatcher.group(1);
        }

        return null;
    }

    private String extractJsonValue(String json, String fieldName) {
        if (json == null || fieldName == null || fieldName.isBlank()) {
            return null;
        }
        Pattern pattern = Pattern.compile("\"" + Pattern.quote(fieldName) + "\"\\s*:\\s*\"([^\"]+)\"");
        Matcher matcher = pattern.matcher(json);
        return matcher.find() ? matcher.group(1) : null;
    }

    private String escapeJson(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", "")
                .replace("\n", " ");
    }
}
