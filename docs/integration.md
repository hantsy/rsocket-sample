# RSocket with Spring Integration

Spring Integration adds first-class RSocket support to its messaging model: an RSocket server can
act as an inbound gateway in an Integration flow, and an Integration flow can drive an outbound
RSocket gateway.

!!! note
    A general introduction to the Spring Integration RSocket support is published in the
    [Spring WebFlux Cookbook](https://hantsy.github.io/spring-reactive-sample/other/rsocket/integration/).
    This page only walks through the **integration client and server** samples of this repository.

!!! tip
    The sources of these examples live in the [integration](https://github.com/hantsy/rsocket-sample/tree/master/integration) folder of this
    repository.

## Getting started

Alongside the RSocket starter, add Spring Integration and its RSocket support.

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-rsocket</artifactId>
</dependency>

<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-integration</artifactId>
</dependency>

<dependency>
    <groupId>org.springframework.integration</groupId>
    <artifactId>spring-integration-rsocket</artifactId>
</dependency>
```

The server exposes an RSocket endpoint over TCP on port 7000:

```properties
spring.rsocket.server.port=7000
spring.rsocket.server.transport=tcp

# auto configure the Spring Integration RSocket server.
spring.integration.rsocket.server.messageMappingEnabled=true
```

## The server side: an inbound gateway

The **integration/server** application declares a `ServerRSocketConnector` and an `IntegrationFlow`
with an RSocket inbound gateway. The flow receives a `Flux` on the `/uppercase` route and
transforms every element to uppercase:

```java
@SpringBootApplication
@EnableIntegration
public class ServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(ServerApplication.class, args);
    }

    // see PR: https://github.com/spring-projects/spring-boot/pull/18834
    @Bean
    ServerRSocketMessageHandler serverRSocketMessageHandler(RSocketStrategies rSocketStrategies) {
        var handler = new ServerRSocketMessageHandler(true);
        handler.setRSocketStrategies(rSocketStrategies);
        return handler;
    }

    @Bean
    public ServerRSocketConnector serverRSocketConnector(ServerRSocketMessageHandler serverRSocketMessageHandler) {
        return new ServerRSocketConnector(serverRSocketMessageHandler);
    }

    @Bean
    public IntegrationFlow rsocketUpperCaseFlow(ServerRSocketConnector serverRSocketConnector) {
        return IntegrationFlow
                .from(RSockets.inboundGateway("/uppercase")
                        .requestElementType(ResolvableType.forClass(String.class))
                        .interactionModels(RSocketInteractionModel.requestChannel)
                        .rsocketConnector(serverRSocketConnector)
                )
                .<Flux<String>, Flux<String>>transform((flux) -> flux.map(String::toUpperCase))
                .get();
    }

}
```

Reading the wiring:

1. The custom `ServerRSocketMessageHandler` shares the Boot auto-configured `RSocketStrategies`
   (including the codecs) with the Integration message handler.
2. `RSockets.inboundGateway("/uppercase")` maps the `/uppercase` route to the flow,
   `interactionModels(requestChannel)` narrows it to the channel model, which means a `Flux` in
   and a `Flux` out.
3. The `transform` step uppercases every incoming element. After that, any Integration DSL step
   such as `.filter`, `.split` or `.enrichHeaders` can follow.

!!! note
    Spring Integration 7 removed the `IntegrationFlows` factory class. Declare the flows with the
    static `IntegrationFlow.from(...)` methods instead, as shown above.

The **integration/server-vanilla** sample shows the same inbound gateway without the Spring Boot
auto-configuration, it declares the connector with the host and the port directly:

```java
@Bean
public ServerRSocketConnector serverRSocketConnector() {
    return new ServerRSocketConnector("localhost", 7000);
}
```

The **integration/server-regular** sample does not use Spring Integration at all, it handles the
`/uppercase` route with a plain Spring Boot `@Controller`:

```java
@Controller
class UpperCaseHandler {

    @MessageMapping("/uppercase")
    public Flux<String> uppercase(Flux<String> input) {
        return input.map(String::toUpperCase);
    }
}
```

## The client side: an outbound gateway

The **integration/client** application declares a `ClientRSocketConnector` pointing at the server
and an outbound gateway flow that exposes the remote call as a `Function<Flux<String>, Flux<String>>`:

```java
@Bean
public ClientRSocketConnector clientRSocketConnector(
        @Value("${rsocket.client.host:localhost}") String host,
        @Value("${rsocket.client.port:7000}") int port) {
    ClientRSocketConnector clientRSocketConnector = new ClientRSocketConnector(host, port);
    clientRSocketConnector.setAutoStartup(false);
    return clientRSocketConnector;
}

@Bean
public IntegrationFlow rsocketUpperCaseRequestFlow(ClientRSocketConnector clientRSocketConnector) {
    return IntegrationFlow
            .from(Function.class)
            .handle(RSockets.outboundGateway("/uppercase")
                    .interactionModel((message) -> RSocketInteractionModel.requestChannel)
                    .expectedResponseType("T(java.lang.String)")
                    .clientRSocketConnector(clientRSocketConnector))
            .get();
}
```

The result is a bean of type `Function<Flux<String>, Flux<String>>` that the web layer can inject
and call directly:

```java
@RestController
class HelloController {

    @Autowired()
    @Lazy
    @Qualifier("rsocketUpperCaseRequestFlow.gateway")
    private Function<Flux<String>, Flux<String>> rsocketUpperCaseFlowFunction;

    @GetMapping(value = "hello", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> uppercase() {
        return rsocketUpperCaseFlowFunction.apply(Flux.just("a", "b", "c", "d"));
    }
}
```

The **integration/client-regular** sample uses the Spring Boot RSocket starter instead, it sends the
same request channel with a plain `RSocketRequester`:

```java
@GetMapping(value = "hello", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
public Flux<String> uppercase() {
    return requesterMono.flatMapMany(
            rSocketRequester -> rSocketRequester.route("/uppercase")
                    .data(Flux.just("a", "b", "c", "d"))
                    .retrieveFlux(String.class)
    );
}
```

## Testing

The client samples are tested against a `FakeRSocketServer`, a `@Controller` with
`@MessageMapping` handlers that plays the role of the remote server. The fake server is registered
by a `FakeRSocketServerConfiguration` test configuration, so it runs inside the test context and
behaves like the real server.

The server samples are tested with a test-purpose `RSocketRequester` that connects to the running
server and verifies the result:

```java
@SpringBootTest(properties = "spring.rsocket.server.port=0")
class ServerApplicationTests {

    @LocalRSocketServerPort
    int port;

    @Autowired
    RSocketRequester.Builder rsocketRequesterBuilder;

    @Test
    void shouldUpperCaseTheChannel() {
        RSocketRequester rsocketRequester = rsocketRequesterBuilder
                .connect(TcpClientTransport.create("localhost", this.port))
                .block();

        StepVerifier.create(rsocketRequester.route("/uppercase")
                        .data(Flux.just("a", "b", "c"))
                        .retrieveFlux(String.class))
                .expectNext("A", "B", "C")
                .verifyComplete();
    }
}
```

See the complete examples and tests in the
[integration](https://github.com/hantsy/rsocket-sample/tree/master/integration) folder of this
repository.
