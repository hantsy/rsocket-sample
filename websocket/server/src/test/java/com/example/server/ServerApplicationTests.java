package com.example.server;

import io.rsocket.transport.netty.client.WebsocketClientTransport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.messaging.rsocket.RSocketRequester;
import org.springframework.util.MimeTypeUtils;
import reactor.test.StepVerifier;

import java.net.URI;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ServerApplicationTests {

    @LocalServerPort
    int port;

    @Autowired
    RSocketRequester.Builder rsocketRequesterBuilder;

    RSocketRequester rsocketRequester;

    @BeforeEach
    void connect() {
        this.rsocketRequester = this.rsocketRequesterBuilder
                .dataMimeType(MimeTypeUtils.APPLICATION_JSON)
                .connect(WebsocketClientTransport.create(URI.create("ws://localhost:" + this.port + "/rsocket")))
                .block();
    }

    @AfterEach
    void close() {
        this.rsocketRequester.dispose();
    }

    @Test
    void shouldGreetByName() {
        String response = this.rsocketRequester.route("greet.hantsy")
                .data("{\"message\":\"Welcome to RSocket\"}")
                .retrieveMono(String.class)
                .block();

        assertThat(response).startsWith("Hello hantsy, Welcome to RSocket");
    }

    @Test
    void shouldStreamGreetings() {
        StepVerifier.create(this.rsocketRequester.route("greet-stream")
                        .data("{\"message\":\"Welcome to RSocket\"}")
                        .retrieveFlux(String.class))
                .expectNextMatches(message -> message.startsWith("greet-stream#"))
                .thenCancel()
                .verify(Duration.ofSeconds(10));
    }
}
