package br.com.studyflow;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

@SpringBootTest(webEnvironment = RANDOM_PORT)
class StudyFlowApplicationTests {

    @LocalServerPort
    private int port;

    @Test
    void startsWebServerOnAssignedPort() {
        assertThat(port).isPositive();
    }
}
