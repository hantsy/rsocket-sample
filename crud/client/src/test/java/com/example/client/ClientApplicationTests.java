package com.example.client;

import org.awaitility.Awaitility;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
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
        this.fakeRSocketServer.reset();
        this.webTestClient = WebTestClient.bindToServer()
                .baseUrl("http://localhost:" + this.port)
                .build();
    }

    @Test
    void shouldFindAllPosts() {
        this.webTestClient.get().uri("/posts")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$[0].title").isEqualTo("title1")
                .jsonPath("$[2].title").isEqualTo("title3");

        assertThat(this.fakeRSocketServer.receivedOn("posts.findAll")).isEqualTo(1);
    }

    @Test
    void shouldFindPostsByTitle() {
        this.webTestClient.get().uri("/posts?title=title2")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$[0].title").isEqualTo("title2");

        assertThat(this.fakeRSocketServer.receivedOn("posts.titleContains")).isEqualTo(1);
    }

    @Test
    void shouldFindPostById() {
        this.webTestClient.get().uri("/posts/3")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.title").isEqualTo("title3");

        assertThat(this.fakeRSocketServer.receivedOn("posts.findById.3")).isEqualTo(1);
    }

    @Test
    void shouldSavePost() {
        this.webTestClient.post().uri("/posts")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"title\":\"new title\",\"content\":\"new content\"}")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.id").isEqualTo(4)
                .jsonPath("$.title").isEqualTo("new title");

        assertThat(this.fakeRSocketServer.receivedOn("posts.save")).isEqualTo(1);
    }

    @Test
    void shouldUpdatePost() {
        this.webTestClient.put().uri("/posts/1")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"id\":1,\"title\":\"updated\",\"content\":\"updated\"}")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.id").isEqualTo(1)
                .jsonPath("$.title").isEqualTo("updated");

        assertThat(this.fakeRSocketServer.receivedOn("posts.update.1")).isEqualTo(1);
    }

    @Test
    void shouldDeletePost() {
        this.webTestClient.delete().uri("/posts/2")
                .exchange()
                .expectStatus().isOk();

        Awaitility.await().atMost(Duration.ofSeconds(5))
                .untilAsserted(() -> assertThat(this.fakeRSocketServer.receivedOn("posts.deleteById.2")).isEqualTo(1));
    }
}
