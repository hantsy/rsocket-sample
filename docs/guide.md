# Using RSocket with Spring Boot

[RSocket](https://rsocket.io) is a binary protocol for use on byte stream transports such as TCP,
WebSockets, and Aeron.

It enables the following symmetric interaction models via async message passing over a single
connection:

- request/response (stream of 1)
- request/stream (finite stream of many)
- fire-and-forget (no response)
- channel (bi-directional streams)

There are several implementations provided now, including Javascript, Java, Kotlin etc. In this
guide we explore the official Java implementation - [rsocket-java](https://github.com/rsocket/rsocket-java),
and then the RSocket integration provided by the Spring Framework and Spring Boot.

!!! note
    The samples of this repository are updated to **Spring Boot 4.2** (Spring Framework 7.1,
    Java 21). The **vanilla** sample shows the plain rsocket-java API, the **tcp** sample shows the
    Spring Boot integration.

## rsocket-java

The following example is showing **request/response** usage with rsocket-java.

First of all, create a RSocket server and run it on localhost:7000.

```java
final RSocket responseHandler = new RSocket() {

    @Override
    public Mono<Payload> requestResponse(Payload payload) {
        log.info("received request-response payload: {}", payload.getDataUtf8());
        return Mono.just(DefaultPayload.create("received (" + payload.getDataUtf8() + ") at " + Instant.now()));
    }
};

RSocketServer.create(
                (setupPayload, reactiveSocket) -> Mono.just(responseHandler)
        )
        .bind(TcpServerTransport.create("localhost", PORT))
        .block();
```

In the above codes:

* The `RSocketServer.create(...)` creates the server, the `SocketAcceptor` decides which
  `RSocket` implementation handles the requests of a new connection. The `RSocket` interface
  provides the methods for all the interaction models supported by RSocket, here we only need to
  handle the **request/response** model by overriding the `requestResponse` method.
* The `bind` connects the server to a transport, `TcpServerTransport.create("localhost", PORT)`
  runs it over TCP, the `block()` waits until the server is bound.

Next create a client to connect the existing server and send some data to it.

```java
RSocketConnector.create()
        .connect(TcpClientTransport.create("localhost", PORT))
        .flatMap(r -> r.requestResponse(DefaultPayload.create("Hello")))
        .subscribe(r -> log.info("handled result:#" + r.getDataUtf8()));
```

In the above codes:

* The `RSocketConnector.create()` creates the client side connector.
* The `connect` connects to the server, the transport provides the server info it will connect to.
* The `flatMap` sends a **request/response** request, it requires a response from the server.
* Finally, we can use `subscribe` to display the received response from the server.

The **vanilla** sample contains the same code for all the interaction models, the
`RequestResponseExample`, `RequestStreamExample`, `FireAndForgetExample` and
`RequestChannelExample` classes.

## Spring Boot

Spring integrated RSocket into its messaging infrastructure, and it defines a `RSocketStrategies`
to allow you encode and decode the RSocket payload via Jackson, besides a `RSocketRequester` is
used to interact with the server side.

Using [Spring Initializr](https://start.spring.io), you can generate a Spring Boot project skeleton
in seconds.

* Project type: Maven
* Spring Boot: 4.2.0
* Project Metadata:
    * artifact : server
    * Options/Java : 21
* Dependencies: RSocket, Lombok

The generated codes are archived into a zip file for downloading. Download and extract it into your
favorite IDE. Open the *pom.xml* in your IDE editor, there are two dependencies added.

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-rsocket</artifactId>
</dependency>

<dependency>
    <groupId>org.projectlombok</groupId>
    <artifactId>lombok</artifactId>
    <optional>true</optional>
</dependency>
```

The `spring-boot-starter-rsocket` includes auto-configurations for RSocket integration. For the
server side, it will create a RSocket server automatically from `RSocketProperties`. For example,
we define the server info in the *application.properties*.

```properties
spring.rsocket.server.port=7000
spring.rsocket.server.transport=tcp
```

Start the application in the IDE or run `mvn spring-boot:run`, you will see the server is running at
localhost:7000.

![run](./run.png)

> You can also use RSocket with Webflux, just add the extra `spring-boot-starter-webflux` in the
> project dependencies.

Create a messaging controller.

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
`greet.{name}` route is a request/response handler, `greet-stream` is a request/stream handler
and `greet-channel` is a request/channel handler. The `{name}` part of the route is bound to the
`@DestinationVariable` argument.

Let's create a client application to shake hands with it. Similarly generate it via
[Spring Initializr](https://start.spring.io).

* Project type: Maven
* Spring Boot: 4.2.0
* Project Metadata:
    * artifact : client
    * Options/Java : 21
* Dependencies: RSocket, Reactive Web, Lombok

An extra `spring-boot-starter-webflux` is added because this client is a reactive web application,
and it will run at port 8080.

Declare a `RSocketRequester` bean firstly. We use `RSocketRequester` to interact with the RSocket
server at port 7000.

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

Create a `@RestController` to send a greeting message to the server side.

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

Start the client and the server respectively. And try to access `http://localhost:8080/name/hantsy`
by `curl`.

```bash
curl http://localhost:8080/name/hantsy
```

In the output console of the server application, you can see the information like the following.

![msg](./msg.png)

As you see, the sent message is received.

Check the source codes from [Github](https://github.com/hantsy/rsocket-sample).
