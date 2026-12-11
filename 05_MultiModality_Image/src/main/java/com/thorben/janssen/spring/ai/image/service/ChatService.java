package com.thorben.janssen.spring.ai.image.service;

import org.springframework.ai.image.ImageGeneration;
import org.springframework.ai.image.ImageModel;
import org.springframework.ai.image.ImageOptionsBuilder;
import org.springframework.ai.image.ImagePrompt;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

@Service
public class ChatService {

    private final ImageModel imageModel;

    public ChatService(ImageModel imageModel) {
        this.imageModel = imageModel;
    }

    public Flux<String> chat(String message) {
        // verwendet ein ImageModel, um ein Bild zu generieren
        ImageGeneration imageResult = imageModel.call(
                new ImagePrompt(message,
                         ImageOptionsBuilder.builder()
                                .height(1024)
                                .width(1024)
                                .build()
                )
        ).getResult();

        var response = Flux.just("![Beautiful cat](data:image/png;base64,"+imageResult.getOutput().getB64Json()+")");
        return response;
    }
}
