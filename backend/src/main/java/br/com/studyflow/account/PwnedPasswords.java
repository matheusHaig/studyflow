package br.com.studyflow.account;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.regex.Pattern;

import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
@Profile({"local", "prod"})
class PwnedPasswords {

    private static final Pattern ENTRY = Pattern.compile("[0-9A-F]{35}:[0-9]+");
    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(2))
            .build();

    boolean contains(String password) {
        String digest = rangeDigest(password);
        var request = HttpRequest.newBuilder(URI.create(
                        "https://api.pwnedpasswords.com/range/" + digest.substring(0, 5)))
                .header("Add-Padding", "true")
                .header("User-Agent", "StudyFlow")
                .timeout(Duration.ofSeconds(2))
                .build();
        var pending = client.sendAsync(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.US_ASCII));
        try {
            var response = pending.get(2, TimeUnit.SECONDS);
            if (response.statusCode() != 200) {
                throw unavailable();
            }
            return hasMatch(response.body(), digest.substring(5));
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw unavailable();
        } catch (ExecutionException | TimeoutException failure) {
            throw unavailable();
        } finally {
            pending.cancel(true);
        }
    }

    static boolean hasMatch(String body, String suffix) {
        if (body.isBlank()) {
            throw unavailable();
        }
        for (String row : body.split("\\R")) {
            if (!ENTRY.matcher(row).matches()) {
                throw unavailable();
            }
            if (row.startsWith(suffix) && !row.endsWith(":0")) {
                return true;
            }
        }
        return false;
    }

    // SHA-1 serves only the range protocol. Stored credentials use Argon2id.
    private static String rangeDigest(String password) {
        try {
            var digest = MessageDigest.getInstance("SHA-1").digest(password.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().withUpperCase().formatHex(digest);
        } catch (NoSuchAlgorithmException failure) {
            throw new IllegalStateException(failure);
        }
    }

    private static AccountError unavailable() {
        return new AccountError(HttpStatus.SERVICE_UNAVAILABLE, "registration_unavailable");
    }
}
