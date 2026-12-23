package br.com.studyflow.account;

import java.nio.file.Path;
import java.nio.file.Files;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.context.TestPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

@TestPropertySource(properties = "studyflow.browser-test=true")
class AccountBrowserIT extends AccountHttpTestSupport {
    @TempDir
    Path temporary;

    @Test
    void runsTheBuiltAngularAppAgainstTheRealApi() throws Exception {
        Path output = temporary.resolve("playwright.log");
        var command = new ProcessBuilder("node", "node_modules/@playwright/test/cli.js", "test")
                .directory(Path.of("..", "frontend").toAbsolutePath().normalize().toFile())
                .redirectErrorStream(true).redirectOutput(output.toFile());
        command.environment().put("STUDYFLOW_E2E_BACKEND", origin().toString());
        var process = command.start();
        try {
            assertThat(process.waitFor(70, TimeUnit.SECONDS)).as("Playwright finished").isTrue();
            String report = Files.readString(output);
            assertThat(process.exitValue()).as("Playwright report:%n%s", report).isZero();
            System.out.println(report);
        } finally {
            if (process.isAlive()) {
                process.descendants().forEach(ProcessHandle::destroyForcibly);
                process.destroyForcibly();
            }
        }
    }
}
