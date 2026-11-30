package com.example.server;

import io.rsocket.transport.netty.client.TcpClientTransport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.rsocket.server.LocalRSocketServerPort;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.rsocket.RSocketRequester;
import org.springframework.messaging.rsocket.RSocketStrategies;
import org.springframework.messaging.rsocket.annotation.support.RSocketMessageHandler;
import reactor.core.publisher.Mono;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "spring.rsocket.server.port=0")
class ServerApplicationTests {

    @LocalRSocketServerPort
    int port;

    @Autowired
    RSocketRequester.Builder rsocketRequesterBuilder;

    @Autowired
    RSocketStrategies rsocketStrategies;

    RSocketRequester rsocketRequester;

    @BeforeEach
    void connect() {
        this.rsocketRequester = this.rsocketRequesterBuilder
                .setupRoute("connect")
                .setupData("hantsy")
                .rsocketConnector(connector -> connector.acceptor(
                        RSocketMessageHandler.responder(this.rsocketStrategies, new StatusHandler())))
                .connect(TcpClientTransport.create("localhost", this.port))
                .block();
    }

    @AfterEach
    void close() {
        this.rsocketRequester.dispose();
    }

    @Test
    void shouldRespondToPing() {
        String response = this.rsocketRequester.route("hello")
                .data("Hello RSocket")
                .retrieveMono(String.class)
                .block(Duration.ofSeconds(10));

        assertThat(response).startsWith("received (Hello RSocket) at");
    }

    /**
     * The server pushes a "status" request back to the client during the RSocket setup,
     * so the test requester has to answer it, just like the real client does.
     */
    static class StatusHandler {

        @MessageMapping("status")
        Mono<String> status(@Payload String status) {
            return Mono.just("confirmed");
        }
    }
}
