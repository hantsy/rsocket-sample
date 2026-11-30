package com.example.client;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(FakeRSocketServerConfiguration.class)
class ClientApplicationTests {

    @LocalServerPort
    int port;

    @Autowired
    FakeRSocketServer fakeRSocketServer;

    private WebTestClient webTestClient;

    @DynamicPropertySource
    static void rsocketClientProperties(DynamicPropertyRegistry registry) {
        registry.add("rsocket.client.port", () -> FakeRSocketServerConfiguration.PORT);
    }

    @BeforeEach
    void setup() {
        this.webTestClient = WebTestClient.bindToServer()
                .baseUrl("http://localhost:" + this.port)
                .build();
    }

    @Test
    void shouldUpperCaseTheRequestChannel() {
        this.webTestClient.get().uri("/hello")
                .exchange()
                .expectStatus().isOk()
                .expectBodyList(String.class)
                .value(messages -> assertThat(messages).containsExactly("A", "B", "C", "D"));

        assertThat(this.fakeRSocketServer.receivedCount()).isEqualTo(4);
    }
}
