package com.catalyst.gateway;

import java.io.IOException;
import java.net.ConnectException;
import java.net.UnknownHostException;
import java.util.Optional;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.web.reactive.error.ErrorWebExceptionHandler;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Turns errors raised by the gateway itself into the contract's error format.
 * Error responses from the services pass through unchanged.
 */
@Component
@Order(-2) // runs before Spring Boot's default handler (-1)
public class GatewayErrorHandler implements ErrorWebExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GatewayErrorHandler.class);

    private final ObjectMapper objectMapper;

    public GatewayErrorHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable error) {
        var response = exchange.getResponse();
        if (response.isCommitted()) {
            return Mono.error(error);
        }

        HttpStatus status = statusFor(error);
        if (status.is5xxServerError()) {
            log.error("{} {} failed with {}", exchange.getRequest().getMethod(),
                    exchange.getRequest().getPath(), status, error);
        }

        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        return response.writeWith(Mono.fromCallable(
                () -> response.bufferFactory().wrap(toJson(ApiError.of(status, messageFor(status, exchange))))));
    }

    private static HttpStatus statusFor(Throwable error) {
        if (error instanceof ResponseStatusException e) {
            return Optional.ofNullable(HttpStatus.resolve(e.getStatusCode().value()))
                    .orElse(HttpStatus.INTERNAL_SERVER_ERROR);
        }
        if (error instanceof ConnectException || error instanceof UnknownHostException) {
            return HttpStatus.SERVICE_UNAVAILABLE;
        }
        return error instanceof IOException ? HttpStatus.BAD_GATEWAY : HttpStatus.INTERNAL_SERVER_ERROR;
    }

    private static String messageFor(HttpStatus status, ServerWebExchange exchange) {
        String service = Optional.<Route>ofNullable(
                exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR)).map(Route::getId).orElse("service");
        return switch (status) {
            case NOT_FOUND -> "No API found at " + exchange.getRequest().getPath();
            case SERVICE_UNAVAILABLE -> service + " is not available";
            case GATEWAY_TIMEOUT -> service + " took too long to respond";
            case BAD_GATEWAY -> service + " closed the connection unexpectedly";
            default -> status.getReasonPhrase();
        };
    }

    private byte[] toJson(ApiError body) throws JsonProcessingException {
        return objectMapper.writeValueAsBytes(body);
    }
}
