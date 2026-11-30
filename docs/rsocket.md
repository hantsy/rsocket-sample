# Introducing RSocket

[RSocket](https://rsocket.io) is an application protocol that runs on top of a transport protocol
such as TCP, WebSocket or Aeron. It was designed for reactive applications: a single connection
carries many independent, asynchronous message exchanges.

## Why RSocket

RSocket is not just a request/response protocol, it adds a few properties that the classic
request/response protocols lack:

* **Binary framing** - the frames are compact, there is no text header to parse.
* **Multiplexing** - many logical streams, each identified by a request id, share one connection.
* **Reactive flow control** - the request-n frames drive the flow, a slow consumer slows the
  producer down instead of overflowing a buffer.
* **Cancellation** - a request that is not needed anymore can be cancelled, the server is notified.
* **Routing** - the route of a request travels with the frame, so a server can dispatch the
  requests to different handlers.
* **Keep alive and lease** - the connection can be kept alive and the number of active streams
  can be limited.

## The interaction models

RSocket defines four symmetric interaction models, they are supported by both the client and the
server side:

| Model | Request | Response | Spring API |
| ----- | ------- | -------- | ---------- |
| Request-Response | one payload | one payload | `retrieveMono()` |
| Request-Stream | one payload | a stream of payloads | `retrieveFlux()` |
| Fire-and-Forget | one payload | none | `send()` |
| Channel | a stream of payloads | a stream of payloads | `data(Flux)` and `retrieveFlux()` |

## Routing and composite metadata

The route of a request travels in the metadata part of the frame. Spring uses the composite
metadata format(`message/x.rsocket.composite-metadata.v0`), the routing entry has the type
`0xFE` and its content is the length prefixed route name. That is how a Spring server can
dispatch a request to the handler that declares the matching `@MessageMapping` route.

## The underlying transports

RSocket does not define a transport, the transport is pluggable through the
`ServerTransport` and `ClientTransport` abstractions:

| Transport | When to use it |
| --------- | -------------- |
| TCP | the default, the lowest overhead, it works everywhere |
| WebSocket | browsers, corporate proxies, HTTP infrastructure |
| Aeron | low latency messaging between JVMs |

In rsocket-java the TCP and the WebSocket transports are provided by
`rsocket-transport-netty`:

```java
TcpServerTransport.create("localhost", 7000);
TcpClientTransport.create("localhost", 7000);

WebsocketServerTransport.create("localhost", 8081);
WebsocketClientTransport.create(URI.create("ws://localhost:8081/rsocket"));
```

Spring Boot selects the transport with a property:

```properties
spring.rsocket.server.port=7000
spring.rsocket.server.transport=tcp
```

With the `websocket` transport in a WebFlux application the RSocket endpoint is mounted on the
web server itself, `spring.rsocket.server.mapping-path=/rsocket` declares the path it is
served from. See the [websocket](https://github.com/hantsy/rsocket-sample/tree/master/websocket) sample for the complete application.

## The RSocket Java APIs

The `RSocket` interface is the handler contract, it declares one method per interaction model:

| Method | Interaction model |
| ------ | ----------------- |
| `requestResponse(Payload)` | request-response |
| `requestStream(Payload)` | request-stream |
| `fireAndForget(Payload)` | fire-and-forget |
| `requestChannel(Publisher<Payload>)` | channel |

A server is created with `RSocketServer.create(SocketAcceptor)` and bound to a transport. The
`SocketAcceptor` decides which `RSocket` implementation handles the requests of a new
connection:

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

The client connects with the `RSocketConnector`:

```java
RSocketConnector.create()
        .connect(TcpClientTransport.create("localhost", PORT))
        .flatMap(r -> r.requestResponse(DefaultPayload.create("Hello")))
        .subscribe(r -> log.info("handled result:#" + r.getDataUtf8()));
```

The payload is the unit of the exchange, `DefaultPayload.create(...)` builds one and
`payload.getDataUtf8()` reads it as a String.

The [vanilla](https://github.com/hantsy/rsocket-sample/tree/master/vanilla) sample of this repository contains one example per interaction
model, the `RequestResponseExample`, `RequestStreamExample`, `FireAndForgetExample` and
`RequestChannelExample` classes.

## The Spring APIs

Spring Messaging builds on the same protocol and adds the messaging abstractions on top of it:

* **`RSocketRequester`** - the client side, `route(...)` selects the route, `data(...)` sets
  the payload and `retrieveMono()`, `retrieveFlux()` or `send()` picks the interaction model.
* **`RSocketMessageHandler`** - the server side, the methods annotated with `@MessageMapping`
  are dispatched by route.
* **`RSocketStrategies`** - the codecs, the payloads are encoded and decoded with Jackson.

!!! tip
    The sources of the examples in this guide live in the [vanilla](https://github.com/hantsy/rsocket-sample/tree/master/vanilla) folder of this
    repository.

Continue with [Getting Started](getting-started.md) to build a client and a server with these
APIs.
