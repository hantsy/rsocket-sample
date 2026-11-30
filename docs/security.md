# Spring Security

[Spring Security](https://spring.io/projects/spring-security) is the security framework of the
Spring ecosystem. It protects an application with a chain of filters that authenticate the
incoming request and authorize the action it asks for, and it supports the reactive stack of
Spring Framework through its reactive `SecurityFilterChain` and the reactive
`UserDetailsService` abstractions. Next to the servlet and the WebFlux support, Spring Security
also ships a dedicated RSocket integration in the `spring-security-rsocket` module, it secures
the RSocket setup frame and the routes of the requests.

## Getting Started

Add the following dependencies to your Spring Boot project to enable Spring Security support for
RSocket.

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-rsocket</artifactId>
</dependency>

<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-security</artifactId>
</dependency>

<dependency>
    <groupId>org.springframework.security</groupId>
    <artifactId>spring-security-rsocket</artifactId>
</dependency>
```

## Securing the server

The `@EnableRSocketSecurity` annotation activates the RSocket security support, it makes the
`RSocketSecurity` bean available. The rules are declared with `authorizePayload()`, they are
evaluated per payload exchange, so a route can require a different role than the setup frame.

```java
@Configuration
@EnableRSocketSecurity
class SecurityConfig {

    @Bean
    public PayloadSocketAcceptorInterceptor rsocketInterceptor(RSocketSecurity rsocket) {
        return rsocket
                .authorizePayload(
                        authorize -> {
                            authorize
                                    // must have ROLE_SETUP to make connection
                                    .setup().hasRole("SETUP")
                                    // must have ROLE_ADMIN for routes starting with "greet."
                                    .route("greet*").hasRole("ADMIN")
                                    // any other request must be authenticated
                                    .anyRequest().authenticated();
                        }
                )
                .basicAuthentication(Customizer.withDefaults())
                .build();
    }

    @Bean
    public MapReactiveUserDetailsService userDetailsService(PasswordEncoder passwordEncoder) {
        UserDetails adminUser = User.withUsername("admin")
                .passwordEncoder(passwordEncoder::encode)
                .password("password")
                .roles("ADMIN")
                .build();
        UserDetails setupUser = User.withUsername("setup")
                .passwordEncoder(passwordEncoder::encode)
                .password("password")
                .roles("SETUP")
                .build();

        return new MapReactiveUserDetailsService(adminUser, setupUser);
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

}
```

The rules of the example:

* the **setup** frame needs the `SETUP` role, that is the handshake of the connection;
* the routes that start with `greet` need the `ADMIN` role;
* every other request only has to be authenticated.

The users are declared in a reactive `MapReactiveUserDetailsService`, the passwords are encoded
with the delegating password encoder of Spring Security.

The handler of the secured application is an ordinary messaging controller, the security is
applied by the acceptor interceptor, not by the handler.

```java
@Controller
class GreetingController {

    @MessageMapping("greet")
    Mono<GreetingResponse> greet(GreetingRequest request) {
        return Mono.just(new GreetingResponse("Hello " + request.getName() + " @ " + Instant.now()));
    }
}
```

## How the credentials are sent

The credentials travel in the metadata of the RSocket setup frame. On the client side they are
encoded with the `BasicAuthenticationEncoder` of `spring-security-rsocket`, on the server side
they are decoded with the matching `BasicAuthenticationDecoder`, and the `basicAuthentication()`
customizer of `RSocketSecurity` wires both of them.

```java
import org.springframework.boot.rsocket.messaging.RSocketStrategiesCustomizer;
import org.springframework.http.codec.json.JacksonJsonDecoder;
import org.springframework.http.codec.json.JacksonJsonEncoder;
import org.springframework.security.rsocket.metadata.BasicAuthenticationDecoder;
import org.springframework.security.rsocket.metadata.BasicAuthenticationEncoder;

@Bean
RSocketStrategiesCustomizer rSocketStrategiesCustomizer() {
    return (b) -> b.decoder(new BasicAuthenticationDecoder(), new JacksonJsonDecoder())
            .encoder(new BasicAuthenticationEncoder(), new JacksonJsonEncoder())
            .build();
}
```

!!! note
    Spring Boot 4 registers the Jackson 3 codecs, the `JacksonJsonDecoder` and the
    `JacksonJsonEncoder`, with the `RSocketStrategies` out of the box, so they only have to be
    declared here when they are customized. The Jackson 2 flavours, the `Jackson2JsonDecoder` and
    the `Jackson2JsonEncoder`, are not on the classpath anymore.

!!! note
    Spring Security 7 moved the `BasicAuthenticationDecoder` and the `BasicAuthenticationEncoder`
    to the `org.springframework.security.rsocket.metadata` package, and Spring Boot 4 moved the
    `RSocketStrategiesCustomizer` to the `org.springframework.boot.rsocket.messaging` package.

!!! note
    Bearer tokens are supported as well, the `BearerTokenAuthenticationEncoder` encodes a token
    that is validated by the resource server configuration of Spring Security.

!!! tip
    The sources of this guide live in the [security](https://github.com/hantsy/rsocket-sample/tree/master/security) folder of this repository.

Check the source codes of the **security** sample in this repository.
