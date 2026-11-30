package com.example.client;

import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Controller;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * A fake RSocket server that mimics the post server of the crud sample.
 * <p>
 * Every handler records the route it received, so the tests can verify which route the client
 * used, just like a WireMock stub would.
 */
@Controller
public class FakeRSocketServer {

    private final Map<Integer, Post> posts = Collections.synchronizedMap(new LinkedHashMap<>());

    private final AtomicInteger sequence = new AtomicInteger(3);

    private final List<String> received = new CopyOnWriteArrayList<>();

    public FakeRSocketServer() {
        reset();
    }

    /**
     * Restores the initial posts, so that every test starts from the same state.
     */
    public void reset() {
        synchronized (this.posts) {
            this.posts.clear();
            this.posts.put(1, Post.builder().id(1).title("title1").content("content1").build());
            this.posts.put(2, Post.builder().id(2).title("title2").content("content2").build());
            this.posts.put(3, Post.builder().id(3).title("title3").content("content3").build());
        }
        this.sequence.set(3);
        this.received.clear();
    }

    public List<String> received() {
        return List.copyOf(this.received);
    }

    public long receivedOn(String route) {
        return this.received.stream().filter(route::equals).count();
    }

    @MessageMapping("posts.findAll")
    public Flux<Post> all() {
        this.received.add("posts.findAll");
        return Flux.fromIterable(snapshot());
    }

    @MessageMapping("posts.titleContains")
    public Flux<Post> titleContains(@Payload String title) {
        this.received.add("posts.titleContains");
        return Flux.fromIterable(snapshot())
                .filter(post -> post.getTitle().contains(title));
    }

    @MessageMapping("posts.findById.{id}")
    public Mono<Post> get(@DestinationVariable("id") Integer id) {
        this.received.add("posts.findById." + id);
        return Mono.justOrEmpty(this.posts.get(id));
    }

    @MessageMapping("posts.save")
    public Mono<Post> create(@Payload Post post) {
        this.received.add("posts.save");
        Post saved = Post.builder()
                .id(this.sequence.incrementAndGet())
                .title(post.getTitle())
                .content(post.getContent())
                .build();
        this.posts.put(saved.getId(), saved);
        return Mono.just(saved);
    }

    @MessageMapping("posts.update.{id}")
    public Mono<Post> update(@DestinationVariable("id") Integer id, @Payload Post post) {
        this.received.add("posts.update." + id);
        Post updated = Post.builder()
                .id(id)
                .title(post.getTitle())
                .content(post.getContent())
                .build();
        this.posts.put(id, updated);
        return Mono.just(updated);
    }

    @MessageMapping("posts.deleteById.{id}")
    public Mono<Void> delete(@DestinationVariable("id") Integer id) {
        this.received.add("posts.deleteById." + id);
        this.posts.remove(id);
        return Mono.empty();
    }

    private List<Post> snapshot() {
        synchronized (this.posts) {
            return new ArrayList<>(this.posts.values());
        }
    }
}
