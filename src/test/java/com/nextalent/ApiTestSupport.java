package com.nextalent;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;

import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;

abstract class ApiTestSupport {
    private static final HttpClient HTTP = HttpClient.newHttpClient();

    @LocalServerPort
    int port;

    record Result(int status, String body, HttpResponse<String> response) {
        <T> T read(String path) {
            return JsonPath.read(body, path);
        }

        String reason() {
            return read("$.details.reason");
        }

        String code() {
            return read("$.code");
        }
    }

    static EmbeddedPostgres startPostgres() {
        try {
            return EmbeddedPostgres.start();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    static void configure(DynamicPropertyRegistry registry, EmbeddedPostgres postgres) {
        registry.add("spring.datasource.url", () -> postgres.getJdbcUrl("postgres", "postgres"));
        registry.add("spring.datasource.username", () -> "postgres");
        registry.add("spring.datasource.password", () -> "postgres");
        registry.add("app.auth.jwt-secret", () -> "test-secret-with-at-least-32-characters");
    }

    Result call(String method, String path, String token, String body, String... headers) {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
        if (body != null) request.header("Content-Type", "application/json");
        if (token != null) request.header("Authorization", "Bearer " + token);
        if (headers.length > 0) request.headers(headers);
        try {
            HttpResponse<String> response = HTTP.send(request.build(), HttpResponse.BodyHandlers.ofString());
            return new Result(response.statusCode(), response.body(), response);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    Result login(String email, String password) {
        return call("POST", "/api/v1/auth/login", null, "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}");
    }

    <T> T field(Result result, String path) {
        return result.read(path);
    }

    void assertError(Result result, int status, String code, String reason) {
        assertThat(result.status()).isEqualTo(status);
        assertThat(result.code()).isEqualTo(code);
        assertThat(result.reason()).isEqualTo(reason);
    }

    List<Integer> together(Callable<Integer> first, Callable<Integer> second) throws Exception {
        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            List<Future<Integer>> results = pool.invokeAll(List.of(first, second));
            return List.of(results.get(0).get(), results.get(1).get());
        }
    }

    String pair(String participant, String vacancy) {
        return "{\"participantId\":\"" + participant + "\",\"vacancyId\":\"" + vacancy + "\"}";
    }

    Result get(String path, String token) {
        return call("GET", "/api/v1" + path, token, null);
    }

    Result post(String path, String token, String body) {
        return call("POST", "/api/v1" + path, token, body);
    }

    Result put(String path, String token, String body) {
        return call("PUT", "/api/v1" + path, token, body);
    }

    Result delete(String path, String token) {
        return call("DELETE", "/api/v1" + path, token, null);
    }
}
