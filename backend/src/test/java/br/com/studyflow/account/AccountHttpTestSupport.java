package br.com.studyflow.account;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.HttpCookie;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.time.Clock;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("local")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@Import(AccountHttpTestSupport.TimeConfiguration.class)
abstract class AccountHttpTestSupport {
    private static final JsonMapper JSON = new JsonMapper();

    @LocalServerPort
    int port;

    @MockitoBean
    PwnedPasswords passwordCheck;

    @Autowired
    TestClock clock;

    @BeforeEach
    void startWithFreshAttemptWindows() {
        advance(Duration.ofHours(25));
    }

    void advance(Duration duration) {
        clock.now = clock.now.plus(duration);
    }

    URI origin() {
        return URI.create("http://127.0.0.1:" + port);
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class TimeConfiguration {
        @Bean
        @Primary
        TestClock testClock() {
            return new TestClock();
        }
    }

    static final class TestClock extends Clock {
        private volatile Instant now = Instant.now();

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return Clock.fixed(now, zone);
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    final class Client {
        private final CookieManager cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
        private final HttpClient http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5)).cookieHandler(cookies).build();

        HttpResponse<String> get(String path) throws Exception {
            return send(request(path));
        }

        HttpResponse<String> activity() throws Exception {
            return send(request("session").header("X-StudyFlow-Activity", "user"));
        }

        HttpResponse<String> credentials(String path, String email, String password) throws Exception {
            return post(path, Map.of("email", email, "password", password));
        }

        HttpResponse<String> post(String path, Map<String, String> body) throws Exception {
            return change("POST", path, body);
        }

        HttpResponse<String> change(String method, String path, Map<String, ?> body) throws Exception {
            assertThat(get("csrf").statusCode()).isEqualTo(204);
            return send(request(path).header("X-XSRF-TOKEN", cookie("XSRF-TOKEN").getValue())
                    .header("Content-Type", "application/json")
                    .method(method, HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body))));
        }

        HttpResponse<String> send(HttpRequest.Builder request) throws Exception {
            return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        }

        HttpRequest.Builder request(String path) {
            return HttpRequest.newBuilder(origin().resolve("/api/auth/").resolve(path))
                    .timeout(Duration.ofSeconds(10));
        }

        HttpCookie cookie(String name) {
            return cookies.getCookieStore().getCookies().stream()
                    .filter(cookie -> cookie.getName().equals(name)).findFirst().orElseThrow();
        }
    }
}
