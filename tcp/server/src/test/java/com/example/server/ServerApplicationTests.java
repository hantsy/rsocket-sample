package com.example.server;

import io.rsocket.transport.netty.client.TcpClientTransport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.rsocket.server.LocalRSocketServerPort;
import org.springframework.messaging.rsocket.RSocketRequester;
import org.springframework.util.MimeTypeUtils;
import reactor.test.StepVerifier;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "spring.rsocket.server.port=0")
class ServerApplicationTests {

    @LocalRSocketServerPort
    int port;

    @Autowired
    RSocketRequester.Builder rsocketRequesterBuilder;

    RSocketRequester rsocketRequester;

    @BeforeEach
    void connect() {
        this.rsocketRequester = this.rsocketRequesterBuilder
                .dataMimeType(MimeTypeUtils.APPLICATION_JSON)
                .connect(TcpClientTransport.create("localhost", this.port))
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

    @Test
    void shouldAcceptFireAndForget() {
        this.rsocketRequester.route("hello")
                .data("{\"message\":\"Welcome to RSocket\"}")
                .send()
                .block(Duration.ofSeconds(10));
    }
}
