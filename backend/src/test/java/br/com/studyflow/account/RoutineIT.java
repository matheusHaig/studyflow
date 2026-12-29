package br.com.studyflow.account;

import java.net.http.HttpRequest;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

class RoutineIT extends AccountHttpTestSupport {
    private static final String PATH = "/api/routine";
    private static final JsonMapper JSON = new JsonMapper();

    private Client register() throws Exception {
        var client = new Client();
        assertThat(client.credentials("register", UUID.randomUUID() + "@example.org",
                UUID.randomUUID().toString()).statusCode()).isEqualTo(201);
        return client;
    }

    private Map<String, Long> block(long subject, long day, long start, long end) {
        return Map.of("subjectId", subject, "day", day, "start", start, "end", end);
    }

    @Test
    void savesOrderedRecurringBlocksAndRejectsStaleOrInvalidChanges() throws Exception {
        var client = new Client();
        var email = UUID.randomUUID() + "@example.org";
        var password = UUID.randomUUID().toString();
        assertThat(client.credentials("register", email, password).statusCode()).isEqualTo(201);
        long id = JSON.readTree(client.get("/api/catalog/subjects").body()).get(0).get("id").asLong();
        var early = block(id, 1, 480, 540);
        var late = block(id, 1, 540, 600);
        var next = block(id, 2, 480, 540);
        var save = client.change("PUT", PATH, Map.of("version", 0, "blocks", List.of(next, late, early)));
        assertThat(save.statusCode()).as(save.body()).isEqualTo(200);
        var expected = Map.of("version", 1, "blocks", List.of(early, late, next));
        assertThat(JSON.readTree(client.get(PATH).body())).isEqualTo(JSON.readTree(JSON.writeValueAsString(expected)));
        assertThat(client.change("PUT", PATH, Map.of("version", 0, "blocks", List.of())).statusCode()).isEqualTo(409);
        for (var invalid : List.of(block(id, 1, 539, 600), block(id, 0, 0, 60),
                block(id, 8, 0, 60), block(id, 1, 700, 700), block(id, 1, 750, 700),
                block(id, 1, -1, 60), block(id, 1, 720, 1441))) {
            var response = client.change("PUT", PATH, Map.of("version", 1, "blocks", List.of(early, invalid)));
            assertThat(response.statusCode()).as(invalid.toString()).isEqualTo(400);
        }
        assertThat(client.get(PATH).body()).isEqualTo(save.body());
        var returning = new Client();
        assertThat(returning.credentials("login", email, password).statusCode()).isEqualTo(200);
        assertThat(returning.get(PATH).body()).isEqualTo(save.body());
        assertThat(client.change("PUT", PATH, Map.of("version", 1, "blocks", List.of())).statusCode()).isEqualTo(200);
        assertThat(JSON.readTree(client.get(PATH).body()).get("blocks").size()).isZero();
    }

    @Test
    void keepsSubjectColorsPrivateAndRejectsInvalidOrForeignChanges() throws Exception {
        var alice = register();
        var bob = register();
        String subjects = "/api/catalog/subjects";
        long id = JSON.readTree(alice.get(subjects).body()).get(0).get("id").asLong();
        long own = JSON.readTree(alice.post(subjects, Map.of("name", "Cor privada")).body()).get("id").asLong();
        var blocks = List.of(block(id, 1, 480, 540), block(id, 3, 600, 700));
        var saved = alice.change("PUT", PATH, Map.of("version", 0, "blocks", blocks,
                "colors", Map.of(id, "#2583ab")));
        assertThat(saved.statusCode()).as(saved.body()).isEqualTo(200);
        assertThat(alice.get(PATH).body()).contains("#2583ab");
        assertThat(bob.get(PATH).body()).doesNotContain("#2583ab");
        assertThat(bob.change("PUT", PATH, Map.of("version", 0, "blocks", blocks,
                "colors", Map.of(own, "#abcdef"))).statusCode()).isEqualTo(400);
        assertThat(alice.change("PUT", PATH, Map.of("version", 1, "blocks", blocks,
                "colors", Map.of(id, "invalid"))).statusCode()).isEqualTo(400);
        assertThat(alice.get(PATH).body()).isEqualTo(saved.body());
        assertThat(alice.change("PUT", PATH, Map.of("version", 1, "blocks", blocks)).body()).contains("#2583ab");
    }

    @Test
    void protectsPrivateSubjectsAndRollsBackTheWholeReplacement() throws Exception {
        assertThat(new Client().get(PATH).statusCode()).isEqualTo(401);
        var alice = register();
        var bob = register();
        assertThat(bob.send(bob.request(PATH).PUT(HttpRequest.BodyPublishers.noBody())).statusCode()).isEqualTo(403);
        String subjects = "/api/catalog/subjects";
        long own = JSON.readTree(alice.post(subjects, Map.of("name", "Estudo privado")).body()).get("id").asLong();
        long shared = JSON.readTree(bob.get(subjects).body()).get(0).get("id").asLong();
        var privateBlock = block(own, 7, 600, 660);
        var publicBlock = block(shared, 3, 600, 660);
        assertThat(alice.change("PUT", PATH, Map.of("version", 0, "blocks", List.of(privateBlock))).statusCode())
                .isEqualTo(200);
        var saved = bob.change("PUT", PATH, Map.of("version", 0, "blocks", List.of(publicBlock)));
        assertThat(saved.statusCode()).isEqualTo(200);
        var refused = bob.change("PUT", PATH, Map.of("version", 1, "blocks",
                List.of(block(shared, 2, 0, 60), privateBlock)));
        assertThat(refused.statusCode()).isEqualTo(400);
        assertThat(bob.get(PATH).body()).isEqualTo(saved.body());
        assertThat(alice.get(PATH).body()).contains("\"day\":7");
    }
}
