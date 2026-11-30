# RSocket by Examples

> The samples are updated to **Spring Boot 4.2** (Spring Framework 7.1, Java 21, Maven 3.10.2).

Sample codes of [RSocket](https://rsocket.io) and Spring RSocket integration.

RSocket is a binary protocol for use on byte stream transports such as TCP and WebSocket. It
enables the following symmetric interaction models via async message passing over a single
connection:

- request/response (stream of 1)
- request/stream (finite stream of many)
- fire-and-forget (no response)
- channel (bi-directional streams)

## Guides

* [The RSocket Protocol](rsocket.md) - the protocol, the underlying transports and the RSocket
  Java APIs.
* [Getting Started with Spring Boot](getting-started.md) - a client and a server built with the
  Spring Boot RSocket starter.
* [RSocket with Spring Security](security.md) - securing the setup frame and the routes of the
  requests.
* [Server Side RSocketRequester](server-requester.md) - pushing messages from the server to its
  clients.
* [RSocket with Spring Integration](integration.md) - the Spring Integration inbound and outbound
  gateway samples.

## Blog

The articles below were published on Medium, they are kept here for reference.

* [Using RSocket with Spring Boot](blog/using-rsocket-with-spring-boot.md) - the original
  walkthrough of the rsocket-java API and the Spring Boot integration.
* [Building a CRUD Application](blog/building-a-crud-application.md) - the original walkthrough of
  the **crud** sample, a client and a server that exchange R2DBC backed posts.

## Samples

Every sample is a standalone Maven project, there is no aggregator POM in the root of the
repository, so each of them is built and released on its own.

| Sample | Description |
| ------ | ----------- |
| **vanilla** | The plain rsocket-java API, one example per interaction model. |
| **tcp** | Spring Boot based application using the TCP protocol between the client and the server. |
| **websocket** | The same as **tcp**, but WebSocket is used as the transport protocol in a WebFlux server. |
| **security** | Spring Security RSocket integration. |
| **server-requester** | Sending messages to the client via the server side `RSocketRequester`. |
| **integration** | Spring Integration RSocket inbound and outbound gateways. |
| **crud** | Client and server CRUD interaction sample. |

The **integration** sample is made up of the following projects:

| Sample | Description |
| ------ | ----------- |
| **client** | Sending messages to the server via the Spring Integration RSocket OutboundGateway. |
| **client-regular** | A simple example using the Spring Boot RSocket starter, aka `RSocketRequester`. |
| **server-vanilla** | Handling the messages via the Spring Integration RSocket InboundGateway. |
| **server** | Similar to **server-vanilla**, but it reuses the Spring Boot RSocket starter and declares the `ServerRSocketConnector` bean through the `ServerRSocketMessageHandler`. |
| **server-regular** | A simple example using the Spring Boot RSocket starter, aka `@Controller` and `@MessageMapping`. |

## References

* [Spring Framework Reference](https://docs.spring.io/spring-framework/docs/current/spring-framework-reference/web-reactive.html#rsocket)
* [Spring Security Reference](https://docs.spring.io/spring-security/site/docs/current/reference/html/rsocket.html)
* [Spring Boot Reference](https://docs.spring.io/spring-boot/docs/current/reference/htmlsingle/#boot-features-rsocket)
* [Spring Integration Reference](https://docs.spring.io/spring-integration/reference/html/rsocket.html)
