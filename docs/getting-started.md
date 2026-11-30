# Getting Started

Spring Boot ships an auto-configured RSocket server and a `RSocketRequester.Builder`, so a
client and a server are only a few lines of code. This guide walks through the **tcp** sample of
this repository.

## The server

Use [Spring Initializr](https://start.spring.io) to generate a project:

* Project type: Maven
* Spring Boot: 4.2.0
* Project Metadata:
    * artifact : server
    * Options/Java : 25
* Dependencies: RSocket, Lombok

The `spring-boot-starter-rsocket` dependency brings the auto-configurations for the RSocket
integration. For the server side it creates a RSocket server from `RSocketProperties`, so the
server info is declared in the *application.properties*.

```properties
spring.rsocket.server.port=7000
spring.rsocket.server.transport=tcp
```



Create a messaging controller, the routes of the requests are declared with `@MessageMapping`.

```java
@Controller
@Slf4j
class GreetingServerController {

    @MessageMapping("hello")
    public Mono<Void> hello(Greeting p) {
        log.info("received: {} at {}", p, Instant.now());
        return Mono.empty();
    }

    @MessageMapping("greet.{name}")
    public Mono<String> greet(@DestinationVariable String name, @Payload Greeting p) {
        log.info("received: {}, {} at {}", name, p, Instant.now());
        return Mono.just("Hello " + name + ", " + p.getMessage() + " at " + Instant.now());
    }

    @MessageMapping("greet-stream")
    public Flux<String> greetStream(@Payload Greeting p) {
        log.info("received:  {} at {}", p, Instant.now());
        return Flux.interval(Duration.ofSeconds(1))
                .map(i -> "greet-stream#(Hello #" + i + "," + p.getMessage() + ") at " + Instant.now());
    }

    @MessageMapping("greet-channel")
    public Flux<String> greetChannel(@Payload Flux<Greeting> p) {
        log.info("received:  {} at {}", p, Instant.now());
        return p.delayElements(Duration.ofSeconds(1))
                .map(m -> "greet-channel#(" + m + ") at " + Instant.now());
    }

}

@Data
class Greeting {
    String message;
}
```

The `hello` route handles a fire-and-forget request, it returns an empty `Mono`. The
`greet.{name}` route is a request-response handler, `greet-stream` is a request-stream handler
and `greet-channel` is a request/channel handler. The `{name}` part of the route is bound to the
`@DestinationVariable` argument.

Start the application in the IDE or run `mvn spring-boot:run`, the server is running at
localhost:7000.

![run](blog/run.png)

> You can also use RSocket with Webflux, just add the extra `spring-boot-starter-webflux` in the
> project dependencies.

## The client

Generate the client project the same way, the *Dependencies* area should contain *WebFlux*,
*RSocket* and *Lombok*. The extra `spring-boot-starter-webflux` makes it a reactive web
application, it runs at port 8080.

Declare a `RSocketRequester` bean, it is the client side of the connection.

```java
@Bean
public RSocketRequester rSocketRequester(RSocketRequester.Builder b,
        @Value("${rsocket.client.host:localhost}") String host,
        @Value("${rsocket.client.port:7000}") int port) {
    return b.dataMimeType(MimeTypeUtils.APPLICATION_JSON)
            .connect(TcpClientTransport.create(host, port)).block();
}
```

!!! tip
    The host and the port are read from the `rsocket.client.host` and `rsocket.client.port`
    properties, the defaults are `localhost` and `7000`. The tests of the client samples use
    these properties to connect to a fake RSocket server.

Create a `@RestController` that sends the requests, the interaction model is selected by the
method that is called on the request specification.

```java
@Slf4j
@RestController()
@RequiredArgsConstructor
class GreetingController {

    private final RSocketRequester requester;

    @GetMapping("hello")
    Mono<Void> hello() {
        return this.requester.route("hello").data(new Greeting("Welcome to Rsocket")).send();
    }

    @GetMapping(value = "name/{name}")
    Mono<String> greet(@PathVariable String name) {
        return this.requester.route("greet." + name)
                .data(new Greeting("Welcome to RSocket"))
                .retrieveMono(String.class)
                .doOnNext(msg -> log.info("recevied message::" + msg));
    }

    @GetMapping(value = "stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    Flux<String> greetStream() {
        return this.requester.route("greet-stream").data(new Greeting("Welcome to RSocket"))
                .retrieveFlux(String.class)
                .doOnNext(msg -> log.info("received messages::" + msg));
    }

    @GetMapping(value = "channel", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    Flux<String> greetChannel() {
        return this.requester.route("greet-channel").data(
                        Flux.range(0, 10)
                                .map(i -> new Greeting("Welcome to RSocket #" + i))
                )
                .retrieveFlux(String.class)
                .doOnNext(msg -> log.info("received messages::" + msg));
    }
}

@Data
@AllArgsConstructor
class Greeting {
    String message;
}
```  

Start the client and the server respectively, then try to access the endpoints by `curl`.

```bash
curl http://localhost:8080/name/hantsy
```

In the output console of the server application, you can see the information like the following.

![msg](blog/msg.png)

As you see, the sent message is received.

Check the example project in the [tcp](https://github.com/hantsy/rsocket-sample/tree/master/tcp) folder of this repository.

## The WebSocket transport

Alternatively, you can use RSocket over WebSocket. The RSocket endpoint is
mounted on the WebFlux server, so the mapping path has to be declared.

```properties
spring.rsocket.server.mapping-path=/rsocket
spring.rsocket.server.transport=websocket
server.port=8081
```

The client connects to the `ws://` url of the web server.

```java
@Bean
public RSocketRequester rSocketRequester(RSocketRequester.Builder b,
        @Value("${rsocket.client.host:localhost}") String host,
        @Value("${rsocket.client.port:8081}") int port) {
    return b.dataMimeType(MimeTypeUtils.APPLICATION_JSON)
            .connect(WebsocketClientTransport.create(URI.create("ws://" + host + ":" + port + "/rsocket")))
            .block();
}
```

Check the example project in the [websocket](https://github.com/hantsy/rsocket-sample/tree/master/websocket) of this repository.

## Testing

Every sample ships its own test suite, and the tests do not need any external process.

The client samples are tested against a `FakeRSocketServer`, a `@Controller` with
`@MessageMapping` handlers that plays the role of the remote server. The fake server is registered
by a `FakeRSocketServerConfiguration` test configuration, so it runs inside the test context and
behaves like the real server: the same routes, the same payload types and the same interaction
models. It also records the routes it received, so the tests can verify which route the client
used.

```java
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
        this.webTestClient = WebTestClient.bindToServer()
                .baseUrl("http://localhost:" + this.port)
                .build();
    }

    @Test
    void shouldGreetByName() {
        this.webTestClient.get().uri("/name/hantsy")
                .exchange()
                .expectStatus().isOk()
                .expectBody(String.class)
                .isEqualTo("Hello hantsy, Welcome to RSocket");

        assertThat(this.fakeRSocketServer.receivedOn("greet.hantsy")).isEqualTo(1);
    }
}
```

The server samples are tested with a test-purpose `RSocketRequester` that connects to the running
server and verifies the result:

```java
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

    @Test
    void shouldGreetByName() {
        String response = this.rsocketRequester.route("greet.hantsy")
                .data("{\"message\":\"Welcome to RSocket\"}")
                .retrieveMono(String.class)
                .block();

        assertThat(response).startsWith("Hello hantsy, Welcome to RSocket");
    }
}
```

In the Spring boot tests, it provides a `@LocalRSocketServerPort` annotation to inject the port of the running server, so the tests can connect to the server without any external process.

All the other samples of this repository follow the same approach.
