# RSocket Sandbox

> The examples are updated to **Spring Boot 4.2** (Spring Framework 7.1, Java 21, Maven 3.10.2).

Sample codes of RSocket Java and Spring RSocket integration.

## Docs

The documentation is built with [MkDocs Material](https://squidfunk.github.io/mkdocs-material/),
the sources live in the [docs](./docs) folder and are published on
[GitHub Pages](https://hantsy.github.io/rsocket-sample/).

* [The RSocket Protocol](https://hantsy.github.io/rsocket-sample/rsocket/)

* [Getting Started with Spring Boot](https://hantsy.github.io/rsocket-sample/getting-started/)

* [RSocket with Spring Security](https://hantsy.github.io/rsocket-sample/security/)

* [Server Side RSocketRequester](https://hantsy.github.io/rsocket-sample/server-requester/)

* [RSocket with Spring Integration](https://hantsy.github.io/rsocket-sample/integration/)

## Blog

The original articles published on Medium are kept in the [docs/blog](./docs/blog) folder.

* [Using RSocket with Spring Boot](https://hantsy.github.io/rsocket-sample/blog/using-rsocket-with-spring-boot/)([medium's link](https://medium.com/@hantsy/using-rsocket-with-spring-boot-cfc67924d06a))

* [Building a CRUD application with RSocket and Spring](https://hantsy.github.io/rsocket-sample/blog/building-a-crud-application/)

## Sample Codes

* **vanilla** rsocket-java sample

* **tcp** Spring Boot based application using TCP protocol between client and server

* **websocket** Using WebSocket as transport protocol instead in a Webflux server.

* **security** Spring Security RSocket integration.

* **server-requester** Sending message to client via Server `RSocketRequester`.

* **integration** Spring Integration RSocket inbound and outbound gateway.

  * **client** Sending messages to server via Spring Integration RSocket OutboundGateway.
  * **client-regular** Simple example using Spring Boot RSocket Starter aka `RSocketRequester`.
  * **server-vanilla** Handling messages via Spring Integration RSocket InboundGateway.
  * **server** Similar with **server-vanilla**, but reuse Spring Boot RSocket Starter and declare the `ServerRSocketConnector` bean through `ServerRSocketMessageHandler`.
  * **server-regular** Simple example using Spring Boot RSocket Starter aka `@Controller` and `@MessageMapping`.
* **crud** Client and server CRUD interaction sample.
  * **client** Sending messages to server via `RSocketRequester` and TCP protocol.
  * **server** Running on Netty/TCP(no web/http support) and handling request via TCP protocol.

## Project Layout

Every sample is a standalone Maven project, there is no aggregator POM at the root of the repository,
so each of them is built and released on its own.

```text
rsocket-sample
├── crud
│   ├── client             # com.example.client
│   └── server             # com.example.server
├── integration
│   ├── client             # com.example.client
│   ├── client-regular     # com.example.client
│   ├── server             # com.example.server
│   ├── server-regular     # com.example.server
│   └── server-vanilla     # com.example.server
├── security               # com.example.demo
├── server-requester
│   ├── client             # com.example.client
│   └── server             # com.example.server
├── tcp
│   ├── client             # com.example.client
│   └── server             # com.example.server
├── vanilla                # com.example.demo
└── websocket
    ├── client             # com.example.client
    └── server             # com.example.server
```

The samples follow a simple package convention: `com.example` for the shared code,
`com.example.client` for the client samples and `com.example.server` for the server samples.
The `vanilla` and `security` samples are not split into a client and a server, they stay in
`com.example.demo`.

## Building

Java 21 or later and Maven 3.6.3 or later are required. The `crud/server`, `security` and
`vanilla` samples ship the Maven wrapper(3.10.2), so they can be built without a local Maven
installation.

Build a single sample:

```shell
mvn -B clean package --file tcp/server/pom.xml
```

or use the Maven wrapper of the samples that provide one:

```shell
cd vanilla && ./mvnw -B clean package
```

## Testing

Every sample has its own test suite and the tests do not need any external process:

* The **client** samples are tested against a `FakeRSocketServer`, a `@Controller` with
  `@MessageMapping` handlers that plays the role of the remote server. It is registered by a
  `FakeRSocketServerConfiguration` test configuration, so the fake server runs inside the test
  context and behaves like the real server: the same routes, the same payload types and the same
  interaction models. The fake server also records the routes it received, so the tests can verify
  which route the client used.
* The **server** samples are tested with a test-purpose `RSocketRequester` that connects to the
  running server over TCP or WebSocket and exercises the exposed routes.

Run the tests of a single sample:

```shell
mvn -B test --file tcp/client/pom.xml
```

The client samples read the server host and port from the `rsocket.client.host` and
`rsocket.client.port` properties, the defaults are `localhost` and `7000`(8081 for the
WebSocket sample).

## Continuous Integration

Each sample has its own GitHub Actions workflow in [.github/workflows](./.github/workflows), it
builds the sample on every push and pull request that touches it.

Dependency updates are managed by [Dependabot](./.github/dependabot.yml). The Maven updates are
grouped by ecosystem - spring, rsocket, testing, database, lombok and maven - so a dependency bump
lands as a single pull request that touches every sample using it. The GitHub Actions workflows
are updated by a separate `github-actions` entry.

## References

* [Spring Framework Reference](https://docs.spring.io/spring-framework/docs/current/spring-framework-reference/web-reactive.html#rsocket)
* [Spring Security Reference](https://docs.spring.io/spring-security/site/docs/current/reference/html/rsocket.html)
* [Spring Boot Reference](https://docs.spring.io/spring-boot/docs/current/reference/htmlsingle/#boot-features-rsocket)
* [Spring Integration Reference](https://docs.spring.io/spring-integration/reference/html/rsocket.html)
* [RSocket Using Spring Boot](https://www.baeldung.com/spring-boot-rsocket) by Baeldung
* [RSocket Messaging with Spring](https://www.youtube.com/watch?v=iSSrZoGtoSE)
* [Reactive Architectures with RSocket and Spring Cloud Gateway](https://www.youtube.com/watch?v=PfbycN_eqhg)

* [bclozel/spring-flights](https://github.com/bclozel/spring-flights)
* [spring-projects/spring-security — RSocket samples](https://github.com/spring-projects/spring-security/tree/main/samples/boot/hellorsocket)
* [spencergibb/rsocket-routing-sample](https://github.com/spencergibb/rsocket-routing-sample)
