package com.thorben.janssen.spring.ai.prompting.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.template.st.StTemplateRenderer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.Map;

@Service
public class ChatService {

    private final ChatClient chatClient;

    @Value("classpath:/prompts/user-base.st")
    Resource userBasePrompt;

    public ChatService(ChatClient.Builder chatClientBuilder,
                       @Value("classpath:/prompts/system.txt")
                       Resource systemPrompt) {
        chatClient = chatClientBuilder
                .defaultAdvisors(SimpleLoggerAdvisor.builder().build())
                .defaultSystem(systemPrompt)
                .build();
    }

    public Flux<String> chat(String message) {
        // Definiere ein PromptTemplate mit Platzhalter
        var promptTemplate = new PromptTemplate("Beantworte die folgende Frage und zeige mind. 1 Codebeispiel: {Frage}");
        //        var promptTemplate = new PromptTemplate(userBasePrompt);
        var response = chatClient.prompt(
                    promptTemplate.create(Map.of("Frage", message))
                )
                .stream()
                .content();

        // Definiere ein PromptTemplate mit eigenem Renderer
        // var promptTemplate = PromptTemplate.builder()
        //         .renderer(StTemplateRenderer.builder().startDelimiterToken('$').endDelimiterToken('$').build())
        //         .template("Beantworte die folgende Frage und zeige mind. 1 Codebeispiel: $Frage$")
        //         .build();
        // var response = chatClient.prompt(
        //                 promptTemplate.create(Map.of("Frage", message))
        //         )
        //         .stream()
        //         .content();


        return response;
    }
}
