package com.thorben.janssen.spring.ai.prompting.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
// import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

@Service
public class ChatService {

    private static final String SYSTEM_PROMPT = "Du bist ein freundlicher und hilfsbereiter Senior Java Entwickler.";

    private final ChatClient chatClient;

    public ChatService(ChatClient.Builder chatClientBuilder) {
        chatClient = chatClientBuilder
                // Allgemeine Modellkonfiguration
                .defaultOptions(ChatOptions.builder()
                        .model("qwen3:8b")
                        .temperature(0.7D)
                        .topP(0.8)
                        .topK(20))
                .defaultAdvisors(SimpleLoggerAdvisor.builder().build())
                // Systemprompt
                .defaultSystem(SYSTEM_PROMPT)
                .build();
        // chatClient = chatClientBuilder
        //         // OpenAI-spezifische Systemkonfiguration
        //         .defaultOptions(OpenAiChatOptions.builder()
        //                 .model("gpt-5")
        //                 .reasoningEffort("low")
        //                 .maxCompletionTokens(1500))
        //         .defaultAdvisors(SimpleLoggerAdvisor.builder().build())
        //         // Systemprompt
        //         .defaultSystem(SYSTEM_PROMPT)
        //         .build();
    }

    public Flux<String> chat(String message) {
        // Verwendet den Standard-Systemprompt
//        var response = chatClient.prompt(message).stream().content();

        // Definiert einen Prompt mit System- und Benutzerprompt
//        var systemMessage = SystemMessage.builder().text(SYSTEM_PROMPT).build();
//        var userMessage = UserMessage.builder().text(message).build();
//        var prompt = new Prompt(systemMessage, userMessage);
//        var response = chatClient.prompt(prompt).stream().content();

        // fluent API zur Erstellung eines Prompts
        var response = chatClient.prompt()
                .system(SYSTEM_PROMPT)
                .user(message)
                .stream().content();

        return response;
    }
}
