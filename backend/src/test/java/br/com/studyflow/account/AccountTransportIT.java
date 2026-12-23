package br.com.studyflow.account;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;

import br.com.studyflow.StudyFlowApplication;
import org.apache.catalina.connector.Connector;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.boot.web.server.servlet.context.ServletWebServerApplicationContext;
import org.springframework.context.annotation.Bean;

import static org.assertj.core.api.Assertions.assertThat;

class AccountTransportIT {
    @TempDir
    Path temporary;

    @Test
    void acceptsTlsWithSecureCookiesAndRejectsPlainHttp() throws Exception {
        Path keystore = temporary.resolve("test.p12");
        String storePassword = UUID.randomUUID().toString();
        generateCertificate(keystore, storePassword);
        try (var application = new SpringApplicationBuilder(StudyFlowApplication.class, TransportConfiguration.class)
                .profiles("prod")
                .run("--server.address=127.0.0.1", "--server.port=0", "--server.ssl.enabled=true",
                        "--server.ssl.key-store=" + keystore.toUri(), "--server.ssl.key-store-password=" + storePassword,
                        "--server.ssl.key-store-type=PKCS12", "--studyflow.limits.secret=" + UUID.randomUUID(),
                        "--server.tomcat.remoteip.internal-proxies=192.0.2.10/32")) {
            int tlsPort = ((ServletWebServerApplicationContext) application).getWebServer().getPort();
            int httpPort = application.getBean(Connector.class).getLocalPort();
            var cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
            var client = HttpClient.newBuilder().sslContext(trust(keystore, storePassword))
                    .cookieHandler(cookies).connectTimeout(Duration.ofSeconds(5)).build();

            var csrf = send(client, "https", tlsPort, "csrf");
            assertThat(csrf.statusCode()).isEqualTo(204);
            assertThat(csrf.sslSession()).isPresent();
            assertThat(csrf.headers().firstValue("Set-Cookie").orElseThrow()).contains("Secure", "SameSite=Lax");
            String token = cookies.getCookieStore().getCookies().stream()
                    .filter(cookie -> cookie.getName().equals("XSRF-TOKEN")).findFirst().orElseThrow().getValue();
            var registration = client.send(HttpRequest.newBuilder(uri("https", tlsPort, "register"))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json").header("X-XSRF-TOKEN", token)
                    .POST(HttpRequest.BodyPublishers.ofString("""
                            {"email":"%s@example.org","password":"%s"}
                            """.formatted(UUID.randomUUID(), UUID.randomUUID()))).build(),
                    HttpResponse.BodyHandlers.ofString());
            assertThat(registration.statusCode()).isEqualTo(201);
            assertThat(registration.headers().allValues("Set-Cookie")).anyMatch(cookie ->
                    cookie.startsWith("JSESSIONID=") && cookie.contains("Secure") && cookie.contains("HttpOnly"));
            assertThat(send(client, "https", tlsPort, "session").statusCode()).isEqualTo(200);
            for (String endpoint : new String[]{"session", "csrf"}) {
                var refused = send(client, "http", httpPort, endpoint);
                assertThat(refused.statusCode()).isEqualTo(403);
                assertThat(refused.body()).isEmpty();
            }
            var httpWrite = client.send(HttpRequest.newBuilder(uri("http", httpPort, "login"))
                    .timeout(Duration.ofSeconds(10)).POST(HttpRequest.BodyPublishers.noBody()).build(),
                    HttpResponse.BodyHandlers.ofString());
            assertThat(httpWrite.statusCode()).isEqualTo(403);
            assertThat(httpWrite.body()).isEmpty();
        }
    }

    private static HttpResponse<String> send(HttpClient client, String scheme, int port, String endpoint)
            throws Exception {
        return client.send(HttpRequest.newBuilder(uri(scheme, port, endpoint)).timeout(Duration.ofSeconds(10)).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private static URI uri(String scheme, int port, String endpoint) {
        return URI.create(scheme + "://127.0.0.1:" + port + "/api/auth/" + endpoint);
    }

    private static void generateCertificate(Path keystore, String password) throws Exception {
        String executable = System.getProperty("os.name").startsWith("Windows") ? "keytool.exe" : "keytool";
        var process = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", executable).toString(),
                "-genkeypair", "-keyalg", "EC", "-alias", "studyflow-test", "-dname", "CN=127.0.0.1",
                "-ext", "SAN=IP:127.0.0.1", "-validity", "1", "-storetype", "PKCS12", "-keystore",
                keystore.toString(), "-storepass", password)
                .redirectOutput(ProcessBuilder.Redirect.DISCARD).redirectError(ProcessBuilder.Redirect.DISCARD).start();
        try {
            assertThat(process.waitFor(15, TimeUnit.SECONDS)).isTrue();
            assertThat(process.exitValue()).isZero();
        } finally {
            if (process.isAlive()) process.destroyForcibly();
        }
    }

    private static SSLContext trust(Path keystore, String password) throws Exception {
        var store = KeyStore.getInstance("PKCS12");
        try (var input = Files.newInputStream(keystore)) {
            store.load(input, password.toCharArray());
        }
        var managers = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        managers.init(store);
        var ssl = SSLContext.getInstance("TLS");
        ssl.init(null, managers.getTrustManagers(), null);
        return ssl;
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class TransportConfiguration {
        @Bean
        Connector plainHttpConnector() {
            var connector = new Connector(TomcatServletWebServerFactory.DEFAULT_PROTOCOL);
            connector.setPort(0);
            connector.setProperty("address", "127.0.0.1");
            return connector;
        }

        @Bean
        WebServerFactoryCustomizer<TomcatServletWebServerFactory> additionalHttp(Connector connector) {
            return factory -> factory.addAdditionalConnectors(connector);
        }

        @Bean
        @org.springframework.context.annotation.Primary
        PwnedPasswords mockedPasswordProvider() {
            return org.mockito.Mockito.mock(PwnedPasswords.class);
        }
    }
}
