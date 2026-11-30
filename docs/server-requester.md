# Server Side RSocketRequester

The connection of RSocket is bidirectional, both peers can send requests. Spring Messaging creates
an `RSocketRequester` for the server side of a client connection too, so a server can push
messages to its clients. The **server-requester** sample of this repository shows how it is done.

## The server

A `@ConnectMapping` handler is called when a client sets up the connection, the
`RSocketRequester` of that connection is injected as a handler argument together with the setup
payload.

```java
@Controller
@Slf4j
class GreetingController {

    private final Map<String, RSocketRequester> REQESTER_MAP = new HashMap<>();

    @ConnectMapping("connect")
    void setup(RSocketRequester requester, @Payload String user) {
        log.info("@ConnectMapping(connect), user:{}", user);
        requester.rsocket()
                .onClose()
                .doFinally(
                        f -> REQESTER_MAP.remove(user, requester)
                );
        REQESTER_MAP.put(user, requester);
        log.info("send status back to client...");
        requester.route("status").data("user:" + user + " is connected!")
                .retrieveMono(String.class)
                .subscribe(
                        data -> log.info("received data from the client: {}", data),
                        error -> log.error("error: {}", error),
                        () -> log.info("done")
                );
    }

    @MessageMapping("hello")
    Mono<String> ping(@Payload String message) {
        log.info("@MessageMapping(hello), payload : {}", message);
        return Mono.just("received (" + message + ") at " + LocalDateTime.now());
    }
}
```

Reading the handler:

1. The route of the setup frame is declared with `setupRoute("connect")` on the client side, the
   `@ConnectMapping("connect")` handler matches it.
2. The `RSocketRequester` is bound to that connection only, it is the server side view of the
   client.
3. The `onClose()` callback removes the requester from the map when the connection is closed, so
   the server does not hold a stale requester.
4. The `route("status")` request is a regular request-response exchange, the server sends it to
   the client and the client answers it.

## The client

The client declares the setup route and the setup data, and it registers a responder that answers
the requests of the server.

```java
@Bean
public RSocketRequester rSocketRequester(RSocketRequester.Builder b, RSocketStrategies rSocketStrategies,
        @Value("${rsocket.client.host:localhost}") String host,
        @Value("${rsocket.client.port:7000}") int port) {
    return b.dataMimeType(MimeTypeUtils.APPLICATION_JSON)
            .rsocketConnector(connector -> connector.acceptor(RSocketMessageHandler.responder(rSocketStrategies, new ClientHandler())))
            .setupRoute("connect")
            .setupData("user")
            .connect(TcpClientTransport.create(host, port))
            .block();
}

@Slf4j
class ClientHandler {

    @MessageMapping("status")
    public Mono<String> statusUpdate(String status) {
        log.info("Received (" + status + ") at " + LocalDateTime.now());
        return Mono.just("confirmed").delayElement(Duration.ofSeconds(1));
    }
}
```

The `RSocketMessageHandler.responder(...)` builds the `SocketAcceptor` of the client
connection, the `@MessageMapping("status")` handler answers the request that the server sends
during the setup.

The client exposes the requester to the web layer, so the greeting of the client can be sent to
the server with an ordinary HTTP endpoint.

```java
@Slf4j
@RestController()
@RequiredArgsConstructor
class GreetingController {

    private final RSocketRequester requester;

    @GetMapping("hello")
    Mono<String> hello() {
        return this.requester.route("hello").data("Hello RSocket").retrieveMono(String.class);
    }

}
```

!!! note
    The requester of the client side is the one the server pushes the messages to, the requester
    of the server side is the one the client sends the requests with. Both are created by Spring
    Messaging, they are not the same object.

!!! tip
    The sources of this guide live in the [server-requester](https://github.com/hantsy/rsocket-sample/tree/master/server-requester) folder of this
    repository.

Check the source codes of the **server-requester** sample in this repository.
