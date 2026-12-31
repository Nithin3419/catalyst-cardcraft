package com.catalyst.gateway;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.concurrent.Executors;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GatewayApplicationTests {

    private static final String FRONTEND = "http://localhost:5173";

    // Small stand-ins for the real services. card-service is deliberately not running.
    private static final HttpServer APPLICATION = stub("application-service");
    private static final HttpServer PIN = stub("pin-service");

    @Autowired
    private WebTestClient client;

    @DynamicPropertySource
    static void serviceUrls(DynamicPropertyRegistry registry) {
        registry.add("APPLICATION_SERVICE_URL", () -> url(APPLICATION.getAddress().getPort()));
        registry.add("PIN_SERVICE_URL", () -> url(PIN.getAddress().getPort()));
        registry.add("CARD_SERVICE_URL", () -> url(unusedPort()));
        registry.add("spring.cloud.gateway.server.webflux.httpclient.response-timeout", () -> "1s");
    }

    @AfterAll
    static void stopStubs() {
        APPLICATION.stop(0);
        PIN.stop(0);
    }

    @ParameterizedTest
    @CsvSource({
            "POST, /applications, application-service",
            "GET, /applications/1, application-service",
            "POST, /auth/first-login, pin-service",
            "PUT, /cards/pin, pin-service"
    })
    void sendsEachApiToItsServiceWithBodyAndToken(String method, String path, String service) {
        String body = "GET".equals(method) ? "" : "{\"a\":1}";
        client.method(HttpMethod.valueOf(method)).uri(path)
                .header(HttpHeaders.AUTHORIZATION, "Bearer abc")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body)
                .exchange()
                .expectStatus().isOk()
                .expectBody(String.class)
                .isEqualTo(String.join("|", service, method, path, "Bearer abc", body));
    }

    @Test
    void returnsContractErrorWhenServiceIsDown() {
        client.get().uri("/cards/by-application/1").header(HttpHeaders.ORIGIN, FRONTEND)
                .exchange()
                .expectStatus().isEqualTo(503)
                // Without this header the browser would hide the error from the frontend
                .expectHeader().valueEquals(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, FRONTEND)
                .expectBody()
                .jsonPath("$.timestamp").isNotEmpty()
                .jsonPath("$.status").isEqualTo(503)
                .jsonPath("$.code").isEqualTo("SERVICE_UNAVAILABLE")
                .jsonPath("$.message").isEqualTo("card-service is not available")
                .jsonPath("$.fieldErrors").isEmpty();
    }

    @Test
    void returnsContractErrorWhenServiceIsTooSlow() {
        client.get().uri("/applications/slow").exchange()
                .expectStatus().isEqualTo(504)
                .expectBody().jsonPath("$.code").isEqualTo("GATEWAY_TIMEOUT");
    }

    @Test
    void returnsContractErrorForUnknownPath() {
        client.get().uri("/nothing-here").exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.code").isEqualTo("NOT_FOUND")
                .jsonPath("$.fieldErrors").isArray();
    }

    @Test
    void passesServiceErrorsThroughUnchanged() {
        client.get().uri("/applications/bad").exchange()
                .expectStatus().isBadRequest()
                .expectBody(String.class).isEqualTo("application-service|GET|/applications/bad||");
    }

    @Test
    void allowsPreflightFromFrontend() {
        preflight(FRONTEND)
                .expectStatus().isOk()
                .expectHeader().valueEquals(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, FRONTEND);
    }

    @Test
    void rejectsPreflightFromOtherOrigins() {
        preflight("http://evil.example")
                .expectStatus().isForbidden()
                .expectHeader().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN);
    }

    @Test
    void sendsOneCorsHeaderEvenIfServiceAddsItsOwn() {
        client.get().uri("/applications/1").header(HttpHeaders.ORIGIN, FRONTEND).exchange()
                .expectHeader().valueEquals(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, FRONTEND);
    }

    private WebTestClient.ResponseSpec preflight(String origin) {
        return client.options().uri("/cards/pin")
                .header(HttpHeaders.ORIGIN, origin)
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "PUT")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "authorization,content-type")
                .exchange();
    }

    /** Replies with "service|method|path|authorization|body" so tests can see what arrived. */
    private static HttpServer stub(String name) {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
            server.setExecutor(Executors.newCachedThreadPool(task -> {
                Thread thread = new Thread(task);
                thread.setDaemon(true);
                return thread;
            }));
            server.createContext("/", exchange -> {
                String path = exchange.getRequestURI().getPath();
                if (path.endsWith("/slow")) {
                    pause(3000);
                }
                String token = Optional.ofNullable(exchange.getRequestHeaders().getFirst("Authorization")).orElse("");
                String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                byte[] reply = String.join("|", name, exchange.getRequestMethod(), path, token, body)
                        .getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Access-Control-Allow-Origin", FRONTEND);
                exchange.sendResponseHeaders(path.endsWith("/bad") ? 400 : 200, reply.length);
                exchange.getResponseBody().write(reply);
                exchange.close();
            });
            server.start();
            return server;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static int unusedPort() {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String url(int port) {
        return "http://localhost:" + port;
    }
}
