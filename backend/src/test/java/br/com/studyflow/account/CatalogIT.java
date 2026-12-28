package br.com.studyflow.account;

import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

class CatalogIT extends AccountHttpTestSupport {
    private static final String SUBJECTS = "/api/catalog/subjects";
    private static final JsonMapper JSON = new JsonMapper();

    @Autowired
    JdbcTemplate database;

    @Test
    void sharesInitialCatalogButKeepsCustomTopicsPrivate() throws Exception {
        var alice = register();
        var bob = register();
        var initial = list(alice, SUBJECTS);
        assertThat(initial.size()).isEqualTo(14);
        assertThat(list(bob, SUBJECTS)).isEqualTo(initial);
        for (var subject : initial) {
            assertThat(subject.get("global").asBoolean()).isTrue();
            String path = topics(subject);
            var topics = list(alice, path);
            assertThat(topics.size()).isEqualTo(4);
            assertThat(subject.get("topicCount").asInt()).isEqualTo(topics.size());
            assertThat(list(bob, path)).isEqualTo(topics);
        }

        var global = initial.get(0);
        String path = topics(global);
        var topic = create(alice, path, "  Química   2 (A/B)  ");
        assertThat(topic.get("name").asString()).isEqualTo("Química 2 (A/B)");
        assertThat(topic.get("global").asBoolean()).isFalse();
        assertThat(list(alice, path).toString()).contains("Química 2 (A/B)");
        assertThat(list(bob, path).toString()).doesNotContain("Química 2 (A/B)");
        assertThat(list(alice, SUBJECTS).get(0).get("topicCount").asInt()).isEqualTo(5);
        assertThat(list(bob, SUBJECTS).get(0).get("topicCount").asInt()).isEqualTo(4);
        expect(write(bob, "PATCH", item(path, topic), "Outro"), 404, "item_unavailable");
        create(bob, path, "quimica 2 (a/b)");
        expect(write(alice, "PATCH", item(SUBJECTS, global), "Outro"), 404, "item_unavailable");
        var globalTopic = list(bob, path).valueStream().filter(t -> t.get("global").asBoolean())
                .findFirst().orElseThrow();
        expect(write(alice, "PATCH", item(path, globalTopic), "Outro"), 404, "item_unavailable");
        expect(write(alice, "POST", path, globalTopic.get("name").asString()), 409, "name_in_use");
    }

    @Test
    void keepsItemsAndLinksWithTheirOwnerWhenRenaming() throws Exception {
        var alice = register();
        var bob = register();
        var subject = create(alice, SUBJECTS, "Álgebra");
        String subjectPath = item(SUBJECTS, subject);
        String path = topics(subject);
        assertThat(list(alice, path).size()).isZero();
        assertThat(list(alice, SUBJECTS).valueStream()
                .filter(s -> s.get("id").equals(subject.get("id")))
                .map(s -> s.get("topicCount").asInt())).containsExactly(0);
        assertThat(list(bob, SUBJECTS).toString()).doesNotContain("Álgebra");
        expect(bob.get(path), 404, "item_unavailable");
        expect(write(bob, "PATCH", subjectPath, "Outra"), 404, "item_unavailable");
        expect(write(bob, "POST", path, "Outro"), 404, "item_unavailable");
        expect(write(alice, "POST", SUBJECTS + "/-1/topics", "Outro"), 404, "item_unavailable");
        create(bob, SUBJECTS, "Álgebra");

        var topic = create(alice, path, "Matrizes");
        var second = create(alice, SUBJECTS, "Cálculo");
        create(alice, topics(second), "Matrizes");
        String topicPath = item(path, topic);
        expect(write(alice, "PATCH", item(topics(second), topic), "Outra"), 404, "item_unavailable");
        for (String target : List.of(topicPath, subjectPath)) {
            expect(alice.change("PATCH", target, Map.of("name", "Outra", "ownerId", 0)), 400, "invalid_input");
        }
        expect(alice.change("POST", SUBJECTS, Map.of("name", "Outra", "ownerId", 0)), 400, "invalid_input");
        expect(alice.change("PATCH", topicPath, Map.of("name", "Outra", "subjectId", second.get("id"))),
                400, "invalid_input");
        assertThat(list(alice, path).get(0)).isEqualTo(topic);
        var updated = success(write(alice, "PATCH", subjectPath, "ÁLGEBRA"), 200);
        assertThat(updated.get("id")).isEqualTo(subject.get("id"));
        assertThat(list(alice, SUBJECTS).toString()).contains("ÁLGEBRA");
        var renamed = success(write(alice, "PATCH", topicPath, "Matrizes inversas"), 200);
        assertThat(renamed.get("id")).isEqualTo(topic.get("id"));
        assertThat(list(alice, path).get(0)).isEqualTo(renamed);
        assertThat(list(bob, SUBJECTS).toString()).contains("Álgebra");
    }

    @Test
    void rejectsBadNamesAndConflictsWithoutChangingExistingItems() throws Exception {
        var client = register();
        expect(write(client, "POST", SUBJECTS, "  MATEMATICA "), 409, "name_in_use");
        var subject = create(client, SUBJECTS, "Álgebra");
        String subjectPath = item(SUBJECTS, subject);
        expect(write(client, "PATCH", subjectPath, "fisica"), 409, "name_in_use");
        for (String path : List.of(SUBJECTS, topics(subject))) {
            var first = create(client, path, "Tópico 1");
            String existing = item(path, first);
            create(client, path, "Tópico 2");
            for (String method : List.of("POST", "PATCH")) {
                String url = method.equals("POST") ? path : existing;
                expect(client.change(method, url, Map.of()), 400, "invalid_name");
                expect(client.change(method, url, Map.of("name", 123)), 400, "invalid_name");
                for (String invalid : List.of(" ", " a ", "++", "A".repeat(101))) {
                    expect(write(client, method, url, invalid), 400, "invalid_name");
                }
                expect(write(client, method, url, " TOPICO  2 "), 409, "name_in_use");
            }
            assertThat(list(client, path).toString()).contains("Tópico 1");
            create(client, path, "12");
            success(write(client, "PATCH", existing, "A".repeat(100)), 200);
        }
    }

    @Test
    void enforcesUniqueNamesDuringSimultaneousCreatesAndRenames() throws Exception {
        var client = register();
        var subject = create(client, SUBJECTS, "Minha matéria");
        for (String path : List.of(SUBJECTS, topics(subject))) {
            var first = create(client, path, "Primeiro");
            var second = create(client, path, "Segundo");
            assertSingleWinner(client, path, null, null, "Criação");
            assertSingleWinner(client, path, first, second, "Edição");
            assertSingleWinner(client, path, first, null, "Mista");
        }
    }

    private void assertSingleWinner(Client client, String path, JsonNode first, JsonNode second, String name)
            throws Exception {
        var barrier = new CyclicBarrier(2);
        var calls = List.of(concurrentWrite(client, barrier, path, first, name),
                concurrentWrite(client, barrier, path, second, " " + name + " "));
        try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            var results = pool.invokeAll(calls);
            var one = results.get(0).get();
            var two = results.get(1).get();
            var conflict = one.statusCode() == 409 ? one : two;
            expect(conflict, 409, "name_in_use");
            assertThat((conflict == one ? two : one).statusCode()).isIn(200, 201);
        }
        assertThat(list(client, path).valueStream()
                .filter(item -> name.equals(item.get("name").asString())).count()).isOne();
    }

    @Test
    void rejectsDeletionAndHidingAndRollsBackFailedWrites() throws Exception {
        var client = register();
        var subject = create(client, SUBJECTS, "Meu catálogo");
        var topic = create(client, topics(subject), "Primeiro");
        for (String path : List.of(item(SUBJECTS, subject), item(topics(subject), topic))) {
            assertThat(client.change("DELETE", path, Map.of()).statusCode()).isEqualTo(403);
            expect(client.change("PATCH", path, Map.of("hidden", true)), 400, "invalid_input");
        }
        String unavailable = UUID.randomUUID().toString();
        String constraint = "reject_" + unavailable.replace("-", "");
        database.execute("alter table catalog_topic add constraint " + constraint
                + " check (name <> '" + unavailable + "')");
        try {
            expect(write(client, "POST", topics(subject), unavailable), 503, "temporarily_unavailable");
            expect(write(client, "PATCH", item(topics(subject), topic), unavailable), 503, "temporarily_unavailable");
            var result = list(client, topics(subject));
            assertThat(result.size()).isOne();
            assertThat(result.get(0)).isEqualTo(topic);
        } finally {
            database.execute("alter table catalog_topic drop constraint " + constraint);
        }
    }

    @Test
    void requiresSessionAndCsrfAndOnlyExplicitActivityExtendsIdleLimit() throws Exception {
        var client = new Client();
        assertThat(client.get(SUBJECTS).statusCode()).isEqualTo(401);
        assertThat(write(client, "POST", SUBJECTS, "Sem acesso").statusCode()).isEqualTo(401);
        client = register();
        var subject = create(client, SUBJECTS, "Matéria da sessão");
        String subjectPath = item(SUBJECTS, subject);
        assertThat(write(new Client(), "PATCH", subjectPath, "Sem acesso").statusCode()).isEqualTo(401);
        assertThat(client.send(client.request(SUBJECTS).POST(HttpRequest.BodyPublishers.noBody()))
                .statusCode()).isEqualTo(403);
        advance(Duration.ofMinutes(59));
        assertThat(client.send(client.request(SUBJECTS).header("X-StudyFlow-Activity", "user"))
                .statusCode()).isEqualTo(200);
        advance(Duration.ofMinutes(59));
        assertThat(client.get(SUBJECTS).statusCode()).isEqualTo(200);
        advance(Duration.ofMinutes(1));
        assertThat(client.get(SUBJECTS).statusCode()).isEqualTo(401);
        assertThat(write(client, "POST", SUBJECTS, "Sem acesso").statusCode()).isEqualTo(401);
        assertThat(write(client, "PATCH", subjectPath, "Sem acesso").statusCode()).isEqualTo(401);
        assertThat(database.queryForObject("select count(*) from catalog_subject where name = 'Sem acesso'",
                Integer.class)).isZero();
    }

    private Client register() throws Exception {
        var client = new Client();
        assertThat(client.credentials("register", UUID.randomUUID() + "@example.org",
                UUID.randomUUID().toString()).statusCode()).isEqualTo(201);
        return client;
    }

    private static String topics(JsonNode subject) {
        return item(SUBJECTS, subject) + "/topics";
    }

    private static String item(String path, JsonNode entry) {
        return path + "/" + entry.get("id").asLong();
    }

    private JsonNode list(Client client, String path) throws Exception {
        return success(client.get(path), 200);
    }

    private JsonNode create(Client client, String path, String name) throws Exception {
        return success(write(client, "POST", path, name), 201);
    }

    private Callable<HttpResponse<String>> concurrentWrite(Client client, CyclicBarrier barrier,
                                                          String path, JsonNode target, String name) {
        return () -> {
            barrier.await(5, TimeUnit.SECONDS);
            return target == null ? write(client, "POST", path, name)
                    : write(client, "PATCH", item(path, target), name);
        };
    }

    private HttpResponse<String> write(Client client, String method, String path, String name) throws Exception {
        return client.change(method, path, Map.of("name", name));
    }

    private JsonNode success(HttpResponse<String> response, int expected) {
        assertThat(response.statusCode()).as(response.body()).isEqualTo(expected);
        return JSON.readTree(response.body());
    }

    private void expect(HttpResponse<String> response, int status, String code) {
        assertThat(response.statusCode()).as(response.body()).isEqualTo(status);
        assertThat(response.body()).isEqualTo(JSON.writeValueAsString(Map.of("code", code)));
    }
}
