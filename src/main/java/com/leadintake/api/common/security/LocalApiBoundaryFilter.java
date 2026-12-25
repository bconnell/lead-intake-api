package com.leadintake.api.common.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.net.URI;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Defense in depth for the unauthenticated, loopback-first portfolio API.
 * Host admission is not authentication and does not authorize a remote caller.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class LocalApiBoundaryFilter extends OncePerRequestFilter {

    private final Set<String> allowedHosts;

    public LocalApiBoundaryFilter(@Value("${lead-intake.allowed-hosts}") String configuredHosts) {
        Set<String> hosts = new HashSet<>();
        for (String value : configuredHosts.split(",", -1)) {
            String host = value.strip();
            String normalized = parseHost(host, false);
            if (normalized == null) {
                throw new IllegalArgumentException("Configure exact host names or IP literals, without ports or wildcards.");
            }
            hosts.add(normalized);
        }
        allowedHosts = Set.copyOf(hosts);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        // Lead objects contain contact data. Never authorize caching or MIME sniffing.
        response.setHeader("Cache-Control", "no-store");
        response.setHeader("X-Content-Type-Options", "nosniff");
        Enumeration<String> values = request.getHeaders("Host");
        String authority = values != null && values.hasMoreElements()
                ? values.nextElement()
                : request.getServerName();
        boolean ambiguous = values != null && values.hasMoreElements();
        String host = ambiguous ? null : parseHost(authority, true);
        if (host == null || !allowedHosts.contains(host)) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType("application/problem+json");
            response.getWriter().write("{\"title\":\"Forbidden\",\"status\":403,\"detail\":\"Request host is not allowed.\"}");
            return;
        }
        chain.doFilter(request, response);
    }

    /** Parse only an exact ASCII host authority; never resolve DNS or trust forwarded headers. */
    private static String parseHost(String authority, boolean allowPort) {
        if (authority == null || authority.isEmpty() || authority.length() > 261
                || authority.chars().anyMatch(c -> c <= 32 || c >= 127)) {
            return null;
        }
        try {
            URI uri = URI.create("http://" + authority);
            String host = uri.getHost();
            int port = uri.getPort();
            if (host == null || uri.getRawUserInfo() != null || uri.getRawQuery() != null
                    || uri.getRawFragment() != null || !"".equals(uri.getRawPath())
                    || port == 0 || port > 65535 || (!allowPort && port != -1)) {
                return null;
            }
            // Reject ambiguous authority syntax, including a trailing empty port.
            String canonicalAuthority = host + (port < 0 ? "" : ":" + port);
            if (!canonicalAuthority.equalsIgnoreCase(authority)) {
                return null;
            }
            return host.toLowerCase(Locale.ROOT);
        } catch (IllegalArgumentException invalid) {
            return null;
        }
    }
}
