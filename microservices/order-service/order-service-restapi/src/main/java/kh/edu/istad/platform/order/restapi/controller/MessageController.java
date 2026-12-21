package kh.edu.istad.platform.order.restapi.controller;

import kh.edu.istad.platform.order.domain.message.MessagePublisher;
import kh.edu.istad.platform.order.domain.usecase.MessagePublisherUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import java.util.Map;

@RestController
@RequestMapping({"/api/v1/messages", "/api/test/messages"})
@RequiredArgsConstructor
public class MessageController {

    // Call input port
    private final MessagePublisherUseCase messagePublishUseCase;

    @ResponseStatus(HttpStatus.ACCEPTED)
    @PostMapping
    public Mono<Map<String, Object>> publishMessage(@RequestParam("message") String message) {
        messagePublishUseCase.execute(message);
        return Mono.just(Map.of("message", "Message has been published successfully"));
    }

}