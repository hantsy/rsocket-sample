package com.example.client;

import org.awaitility.Awaitility;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.time.Duration;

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
    void shouldGreetByName() {
        this.webTestClient.get().uri("/name/hantsy")
                .exchange()
                .expectStatus().isOk()
                .expectBody(String.class)
                .isEqualTo("Hello hantsy, Welcome to RSocket");

        assertThat(this.fakeRSocketServer.receivedOn("greet.hantsy")).isEqualTo(1);
    }

    @Test
    void shouldStreamGreetings() {
        this.webTestClient.get().uri("/stream")
                .exchange()
                .expectStatus().isOk()
                .expectBodyList(String.class)
                .value(messages -> assertThat(messages).containsExactly("greet-stream#0", "greet-stream#1"));

        assertThat(this.fakeRSocketServer.receivedOn("greet-stream")).isEqualTo(1);
    }

    @Test
    void shouldExchangeGreetingsOverChannel() {
        this.webTestClient.get().uri("/channel")
                .exchange()
                .expectStatus().isOk()
                .expectBodyList(String.class)
                .hasSize(10);

        assertThat(this.fakeRSocketServer.receivedOn("greet-channel")).isEqualTo(1);
    }

    @Test
    void shouldSendFireAndForget() {
        this.webTestClient.get().uri("/hello")
                .exchange()
                .expectStatus().isOk();

        Awaitility.await().atMost(Duration.ofSeconds(5))
                .untilAsserted(() -> assertThat(this.fakeRSocketServer.receivedOn("hello")).isEqualTo(1));
    }
}
