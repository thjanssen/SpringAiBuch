package com.thorben.janssen.spring.ai.workshop.advisors.service;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SafeGuardAdvisor;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.model.GuardrailRefusal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import com.thorben.janssen.spring.ai.workshop.advisors.advisor.ResponseFormatAdvisor;

import reactor.core.publisher.Flux;

@Service
public class ChatService {

    private static final Logger logger = LoggerFactory.getLogger(ChatService.class);

    private final ChatClient chatClient;

    @Value("classpath:/prompts/system.txt")
    private Resource systemPrompt;

    public ChatService(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder
                .defaultAdvisors(SimpleLoggerAdvisor.builder().build())
                .build();
    }

    public Flux<String> chatWithSafeGuard(String message) {
        var chatResponse = chatClient.prompt(message)
                .advisors(SafeGuardAdvisor.builder()
                    .sensitiveWords(List.of("Inch", "Foot", "Yard", "Mile"))
                    .failureResponse("Diese Frage kann ich nicht beantworten.")
                    .order(5)
                    .build())
                .call()
                .chatResponse();
        if (GuardrailRefusal.isRefusal(chatResponse)) {
            logger.info("Die Anfrage wurde vom SafeGuardAdvisor abgelehnt.");
        }
        return Flux.just(chatResponse.getResult().getOutput().getText());
    }

    public Flux<String> chatWithResponseFormat(String message) {
        return chatClient.prompt(message)
                .system(systemPrompt)
                .advisors(ResponseFormatAdvisor.builder().build())
                .stream()
                .content();
    }
}
