package com.audition.configuration;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.util.StreamUtils;

/**
 * Logging interceptor for RestTemplate that logs HTTP request/response details.
 * Logs request method, URI, headers, and response status/body at DEBUG level.
 */
public class RestTemplateLoggingInterceptor implements ClientHttpRequestInterceptor {

    private static final Logger LOG = LoggerFactory.getLogger(RestTemplateLoggingInterceptor.class);
    private static final int MAX_BODY_LOG_LENGTH = 1000;

    @Override
    public ClientHttpResponse intercept(final HttpRequest request,
                                        final byte @Nullable [] body,
                                        final ClientHttpRequestExecution execution) throws IOException {
        final byte[] requestBody = body == null ? new byte[0] : body;
        logRequest(request, requestBody);
        final long startTime = System.currentTimeMillis();

        final ClientHttpResponse response = execution.execute(request, requestBody);

        final long duration = System.currentTimeMillis() - startTime;
        logResponse(request, response, duration);

        return response;
    }

    private void logRequest(final HttpRequest request, final byte[] body) {
        if (LOG.isDebugEnabled()) {
            LOG.debug("==> Request: {} {}", request.getMethod(), request.getURI());
            LOG.debug("==> Headers:\n{}", formatHeaders(request.getHeaders()));
            if (body.length > 0) {
                final String bodyStr = new String(body, StandardCharsets.UTF_8);
                LOG.debug("==> Body: {}", truncateIfNeeded(bodyStr));
            }
        }
    }

    private void logResponse(final HttpRequest request,
                             final ClientHttpResponse response,
                             final long durationMs) throws IOException {
        if (LOG.isDebugEnabled()) {
            LOG.debug("<== Response: {} {} - Status: {} ({}ms)",
                request.getMethod(),
                request.getURI(),
                response.getStatusCode(),
                durationMs);
            LOG.debug("<== Headers:\n{}", formatHeaders(response.getHeaders()));
            final byte[] bodyBytes = StreamUtils.copyToByteArray(response.getBody());
            final String bodyStr = new String(bodyBytes, StandardCharsets.UTF_8);
            LOG.debug("<== Body: {}", truncateIfNeeded(bodyStr));
        }
    }

    static String formatHeaders(final HttpHeaders headers) {
        final StringBuilder sb = new StringBuilder();
        headers.forEach((name, values) -> {
            // Log only known content metadata. Custom headers can carry credentials too.
            if (HttpHeaders.CONTENT_TYPE.equalsIgnoreCase(name)
                || HttpHeaders.CONTENT_LENGTH.equalsIgnoreCase(name)
                || HttpHeaders.ACCEPT.equalsIgnoreCase(name)) {
                values.forEach(value -> sb.append("      ").append(name).append(": ").append(value).append('\n'));
            } else {
                sb.append("      ").append(name).append(": [redacted]\n");
            }
        });
        return sb.toString().stripTrailing();
    }

    private String truncateIfNeeded(final String text) {
        if (text == null) {
            return "";
        }
        if (text.length() <= MAX_BODY_LOG_LENGTH) {
            return text;
        }
        return text.substring(0, MAX_BODY_LOG_LENGTH) + "...[truncated]";
    }
}
