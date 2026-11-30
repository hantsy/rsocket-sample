package com.example.client;

import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.rsocket.RSocketRequester;
import org.springframework.messaging.rsocket.annotation.ConnectMapping;
import org.springframework.stereotype.Controller;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * A fake RSocket server that mimics the greeting server of the server-requester sample.
 * <p>
 * Just like the real server it pushes a "status" request back to the client while the
 * connection is set up.
 */
@Controller
public class FakeRSocketServer {

    private final List<String> received = new CopyOnWriteArrayList<>();

    public List<String> received() {
        return List.copyOf(this.received);
    }

    public long receivedOn(String route) {
        return this.received.stream().filter(route::equals).count();
    }

    @ConnectMapping("connect")
    public void connect(RSocketRequester requester, @Payload String user) {
        this.received.add("connect");
        requester.route("status")
                .data("user:" + user + " is connected!")
                .retrieveMono(String.class)
                .subscribe();
    }

    @MessageMapping("hello")
    public Mono<String> hello(@Payload String message) {
        this.received.add("hello");
        return Mono.just("received (" + message + ") at " + LocalDateTime.now());
    }
}
