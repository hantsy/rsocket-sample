package com.example.client;

import io.rsocket.core.RSocketServer;
import io.rsocket.frame.decoder.PayloadDecoder;
import io.rsocket.transport.netty.server.WebsocketServerTransport;
import io.rsocket.transport.ServerTransport;
import io.rsocket.transport.netty.server.CloseableChannel;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.messaging.rsocket.RSocketRequester;
import org.springframework.messaging.rsocket.RSocketStrategies;
import org.springframework.messaging.rsocket.annotation.support.RSocketMessageHandler;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.ServerSocket;

/**
 * Registers the fake RSocket server that plays the role of the remote server in the client tests.
 * <p>
 * The fake server listens on a free port and speaks RSocket over WebSocket.
 * The client connects while the application context starts, therefore the fake server is bound
 * eagerly and the {@link RSocketRequester.Builder} bean depends on it.
 */
@TestConfiguration
public class FakeRSocketServerConfiguration {

    /** The port shared by the fake RSocket server and the client under test. */
    public static final int PORT = findFreePort();

    @Bean
    FakeRSocketServer fakeRSocketServer() {
        return new FakeRSocketServer();
    }

    @Bean(destroyMethod = "dispose")
    CloseableChannel fakeRSocketServerChannel(RSocketMessageHandler messageHandler) {
        return RSocketServer.create(messageHandler.responder())
                .payloadDecoder(PayloadDecoder.DEFAULT)
                .bindNow(serverTransport());
    }

    @Bean
    RSocketRequester.Builder rSocketRequesterBuilder(RSocketStrategies rsocketStrategies,
            CloseableChannel fakeRSocketServerChannel) {
        return RSocketRequester.builder().rsocketStrategies(rsocketStrategies);
    }

    static ServerTransport<CloseableChannel> serverTransport() {
        return WebsocketServerTransport.create("localhost", PORT);
    }

    private static int findFreePort() {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
        catch (IOException ex) {
            throw new UncheckedIOException("Cannot find a free port for the fake RSocket server", ex);
        }
    }
}
