package com.example.client;

import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Controller;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * A fake RSocket server that mimics the greeting server of the tcp/websocket sample.
 * <p>
 * Every handler records the route it received, so the tests can verify which route the client
 * used, just like a WireMock stub would.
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

    @MessageMapping("hello")
    public Mono<Void> hello(@Payload Greeting greeting) {
        this.received.add("hello");
        return Mono.empty();
    }

    @MessageMapping("greet.{name}")
    public Mono<String> greet(@DestinationVariable String name, @Payload Greeting greeting) {
        this.received.add("greet." + name);
        return Mono.just("Hello " + name + ", " + greeting.getMessage());
    }

    @MessageMapping("greet-stream")
    public Flux<String> greetStream(@Payload Greeting greeting) {
        this.received.add("greet-stream");
        return Flux.just("greet-stream#0", "greet-stream#1");
    }

    @MessageMapping("greet-channel")
    public Flux<String> greetChannel(@Payload Flux<Greeting> greetings) {
        this.received.add("greet-channel");
        return greetings.map(greeting -> "greet-channel#(" + greeting.getMessage() + ")");
    }
}
