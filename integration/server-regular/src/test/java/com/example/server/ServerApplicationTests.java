package com.example.server;

import io.rsocket.transport.netty.client.TcpClientTransport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.rsocket.server.LocalRSocketServerPort;
import org.springframework.messaging.rsocket.RSocketRequester;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;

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
                .connect(TcpClientTransport.create("localhost", this.port))
                .block();
    }

    @AfterEach
    void close() {
        this.rsocketRequester.dispose();
    }

    @Test
    void shouldUpperCaseTheChannel() {
        StepVerifier.create(this.rsocketRequester.route("/uppercase")
                        .data(Flux.just("a", "b", "c"))
                        .retrieveFlux(String.class))
                .expectNext("A", "B", "C")
                .verifyComplete();
    }
}
