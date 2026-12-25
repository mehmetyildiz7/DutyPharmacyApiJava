package com.mehmetyildiz.dutypharmacy.filter;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

@Component
public class ApiHttpMetricsFilter extends OncePerRequestFilter {

    private final MeterRegistry meterRegistry;

    public ApiHttpMetricsFilter(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        long startedNanos = System.nanoTime();
        Throwable failure = null;
        try {
            filterChain.doFilter(request, response);
        } catch (IOException | ServletException | RuntimeException exception) {
            failure = exception;
            throw exception;
        } finally {
            int status = failure == null ? response.getStatus() : 500;
            String path = normalizePath(request.getRequestURI());
            String outcome = outcome(status);
            String method = request.getMethod();

            Timer.builder("api.http.server.requests")
                    .description("HTTP request duration by normalized API path")
                    .tag("method", method)
                    .tag("path", path)
                    .tag("status", Integer.toString(status))
                    .tag("outcome", outcome)
                    .register(meterRegistry)
                    .record(System.nanoTime() - startedNanos, TimeUnit.NANOSECONDS);

            if (status >= 500 || failure != null) {
                Counter.builder("api.http.server.errors")
                        .description("HTTP 5xx responses and unhandled request failures")
                        .tag("method", method)
                        .tag("path", path)
                        .tag("status", Integer.toString(status))
                        .tag("exception", failure == null ? "none" : failure.getClass().getSimpleName())
                        .register(meterRegistry)
                        .increment();
            }
        }
    }

    private String normalizePath(String requestUri) {
        if (requestUri == null || requestUri.isBlank()) {
            return "/";
        }

        String path = requestUri.toLowerCase(Locale.ROOT);
        if (path.startsWith("/province/getdutypharmacies")) {
            return "/province/getdutypharmacies";
        }
        if (path.startsWith("/province/getnearestdutypharmacies")) {
            return "/province/getnearestdutypharmacies";
        }
        if (path.startsWith("/province/getoutdatedpharmacies")) {
            return "/province/getoutdatedpharmacies";
        }
        if (path.startsWith("/province/getprovinces")) {
            return "/province/getprovinces";
        }
        if (path.startsWith("/province/setdutypharmacyborders")) {
            return "/province/setdutypharmacyborders";
        }
        if (path.startsWith("/province/checkhealth")) {
            return "/province/checkhealth";
        }
        if (path.startsWith("/mobileapp/checkads")) {
            return "/mobileapp/checkads";
        }
        if (path.startsWith("/mobileapp/admin")) {
            return "/mobileapp/admin";
        }
        if (path.startsWith("/collector/duty-pharmacies/replace")) {
            return "/collector/duty-pharmacies/replace";
        }
        if (path.startsWith("/collector/provinces")) {
            return "/collector/provinces";
        }
        if (path.startsWith("/collector/config")) {
            return "/collector/config";
        }
        if (path.startsWith("/metrics/api")) {
            return "/metrics/api";
        }
        if (path.startsWith("/actuator/health")) {
            return "/actuator/health";
        }
        if (path.startsWith("/actuator/metrics")) {
            return "/actuator/metrics";
        }
        if (path.startsWith("/h2-console")) {
            return "/h2-console";
        }

        return path.replaceAll("/[0-9]+", "/{id}");
    }

    private String outcome(int status) {
        if (status >= 500) {
            return "server_error";
        }
        if (status >= 400) {
            return "client_error";
        }
        if (status >= 300) {
            return "redirection";
        }
        if (status >= 200) {
            return "success";
        }

        return "informational";
    }
}
