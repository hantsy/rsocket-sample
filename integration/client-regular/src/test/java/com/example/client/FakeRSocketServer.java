package com.example.client;

import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Controller;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * A fake RSocket server that mimics the upper case server of the integration sample.
 */
@Controller
public class FakeRSocketServer {

    private final List<String> received = new CopyOnWriteArrayList<>();

    public List<String> received() {
        return List.copyOf(this.received);
    }

    public long receivedCount() {
        return this.received.size();
    }

    @MessageMapping("/uppercase")
    public Flux<String> uppercase(@Payload Flux<String> input) {
        return input.map(value -> {
            this.received.add(value);
            return value.toUpperCase();
        });
    }
}
