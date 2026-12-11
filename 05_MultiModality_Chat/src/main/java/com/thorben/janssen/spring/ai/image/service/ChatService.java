package com.thorben.janssen.spring.ai.image.service;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.content.Media;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.OpenAiChatOptions.AudioParameters;
import org.springframework.ai.openai.OpenAiChatOptions.AudioParameters.AudioResponseFormat;
import org.springframework.ai.openai.OpenAiChatOptions.AudioParameters.Voice;
import org.springframework.stereotype.Service;
import org.springframework.util.MimeTypeUtils;

import reactor.core.publisher.Flux;

@Service
public class ChatService {

    private final ChatClient chatClient;

    public ChatService(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder.build();
    }

    public Flux<String> chat(String message) {
       return multimodalChatOutput(message);
    }

    public Flux<String> multimodalChatInput(String imageUrl) {
        // verwendet ein multimodales ChatModel, um ein Bild zu beschreiben
        UserMessage userMessage = UserMessage.builder()
                .text("Erkläre, was du auf dem Bild siehst, und füge ein Markdown-Bild-Element für diese URL "+imageUrl+" in deine Antwort ein.")
                .media(new Media(MimeTypeUtils.IMAGE_JPEG, URI.create(imageUrl)))
                .build();

        var response = chatClient.prompt(new Prompt(userMessage)).stream().content();
        return response;
    }

    public Flux<String> multimodalChatOutput(String question) {
        // verwendet ein multimodales ChatModel, um Text und Audio zu erzeugen
        var audioResponse = chatClient.prompt(question)
                .options(OpenAiChatOptions.builder()
                        .model("gpt-audio-mini")
                        .outputModalities(List.of("text","audio"))
                        .outputAudio(new AudioParameters(Voice.SHIMMER, AudioResponseFormat.MP3)))
                .call()
                .chatResponse();

        AssistantMessage output = audioResponse.getResult().getOutput();
        String text = output.getText();
        byte[] audio = output.getMedia().getFirst().getDataAsByteArray();
        try {
             Files.write(
                    Paths.get("audio.mp3"),
                    audio
            );
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        return Flux.just(text);
    }
}
