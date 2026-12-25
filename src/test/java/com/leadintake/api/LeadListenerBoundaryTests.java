package com.leadintake.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.Socket;
import java.net.ConnectException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class LeadListenerBoundaryTests {

    @Value("${local.server.port}")
    private int port;

    @Test
    void servesRealHttpOnIpv4Loopback() throws Exception {
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .build();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://127.0.0.1:" + port + "/api/leads/stats"))
                .timeout(Duration.ofSeconds(5))
                .GET()
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("\"total\"");
    }

    @Test
    void refusesNonAllowlistedHostOnRealLoopbackConnection() throws Exception {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress("127.0.0.1", port), 3000);
            socket.setSoTimeout(5000);
            String request = "GET /api/leads/stats HTTP/1.1\r\n"
                    + "Host: untrusted.example.test:" + port + "\r\n"
                    + "Connection: close\r\n\r\n";
            socket.getOutputStream().write(request.getBytes(StandardCharsets.US_ASCII));
            String response = new String(socket.getInputStream().readNBytes(2048), StandardCharsets.US_ASCII);
            assertThat(response).startsWith("HTTP/1.1 403");
            assertThat(response).containsIgnoringCase("Cache-Control: no-store");
            assertThat(response).doesNotContain("\"total\"");
        }
    }

    @Test
    void refusesConnectionsOnActiveNonLoopbackIpv4Interfaces() throws Exception {
        List<InetAddress> addresses = new ArrayList<>();
        Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
        while (interfaces != null && interfaces.hasMoreElements()) {
            NetworkInterface network = interfaces.nextElement();
            if (!network.isUp() || network.isLoopback()) {
                continue;
            }
            Enumeration<InetAddress> candidates = network.getInetAddresses();
            while (candidates.hasMoreElements()) {
                InetAddress candidate = candidates.nextElement();
                if (candidate instanceof Inet4Address && !candidate.isLoopbackAddress()) {
                    addresses.add(candidate);
                }
            }
        }
        // No active non-loopback interface means the negative boundary is unproven.
        assumeFalse(addresses.isEmpty(), "No active non-loopback IPv4 interface for listener proof");
        for (InetAddress address : addresses) {
            try (Socket socket = new Socket()) {
                assertThrows(ConnectException.class,
                        () -> socket.connect(new InetSocketAddress(address, port), 1000),
                        "Unexpected listener on " + address.getHostAddress());
            }
        }
    }
}
