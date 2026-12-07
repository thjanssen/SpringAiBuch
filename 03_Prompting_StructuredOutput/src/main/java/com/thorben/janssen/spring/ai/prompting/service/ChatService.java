package com.thorben.janssen.spring.ai.prompting.service;

import org.springframework.ai.chat.client.AdvisorParams;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ResponseEntity;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.client.advisor.StructuredOutputValidationAdvisor;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.util.stream.Collectors;

@Service
public class ChatService {

    private final ChatClient chatClient;

    public ChatService(ChatClient.Builder chatClientBuilder,
                       @Value("classpath:/prompts/system.st")
                       Resource systemPrompt) {
        chatClient = chatClientBuilder
                // Aktiviere native APIs für structured output - NICHT von allen Modellen unterstützt
                // .defaultAdvisors(AdvisorParams.ENABLE_NATIVE_STRUCTURED_OUTPUT)
                .defaultSystem(systemPrompt)
                .build();
    }

    // public Flux<String> chat(String message) {
    //     ResponseEntity<ChatResponse, ClassDescriptionList> responseEntity = chatClient.prompt(message)
    //             .advisors(
    //                     SimpleLoggerAdvisor.builder().order(Ordered.LOWEST_PRECEDENCE - 1).build())
    //             .call()
    //             // Structured Output im JSON-Format
    //             .responseEntity(ClassDescriptionList.class);

    //     ChatResponseMetadata metadata = responseEntity.response().getMetadata();

    //     ClassDescriptionList classDescriptions = responseEntity.entity();
    //     var response = classDescriptions.classDescriptions().stream().map(classDescription -> classDescription.name() + ": " + classDescription.description()).collect(Collectors.joining("\n"));
    //     return Flux.just(metadata.toString() + "\n" + response.toString());
    // }

    public Flux<String> chat(String message) {
        ClassDescriptionList classDescriptions = chatClient.prompt(message)
                .advisors(
                        SimpleLoggerAdvisor.builder().build())
                .call()
                // Structured Output im JSON-Format
            //    .entity(ClassDescriptionList.class);
                // Structured Output im JSON-Format über native API
                .entity(ClassDescriptionList.class, spec -> spec.useProviderStructuredOutput());

        var response = classDescriptions.classDescriptions().stream().map(classDescription -> classDescription.name() + ": " + classDescription.description()).collect(Collectors.joining("\n"));
        return Flux.just(response);
    }

    // public Flux<String> chat(String message) {
    //     ClassDescriptionList classDescriptions = chatClient.prompt(message)
    //             .call()
    //             // Strenger Converter: wirft eine Exception, statt Eigenschaften auf null zu setzen
    //             .entity(new BeanOutputConverter<>(
    //                         ClassDescriptionList.class, 
    //                         JsonMapper.builder()
    //                             // fehlende Eigenschaft im JSON-Dokument -> Exception
    //                             .enable(DeserializationFeature.FAIL_ON_MISSING_CREATOR_PROPERTIES)
    //                             // auf null gesetzte Eigenschaft im JSON-Dokument -> Exception
    //                             .enable(DeserializationFeature.FAIL_ON_NULL_CREATOR_PROPERTIES)
    //                             // unbekannte Eigenschaft im JSON-Dokument -> Exception
    //                             .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
    //                             .build()));

    //     var response = classDescriptions.classDescriptions().stream().map(classDescription -> classDescription.name() + ": " + classDescription.description()).collect(Collectors.joining("\n"));
    //     return Flux.just(response);
    // }

    // public Flux<String> chat(String message) {
    //     ClassDescriptionList classDescriptions = chatClient.prompt(message)
    //             .advisors(
    //                     SimpleLoggerAdvisor.builder().order(Ordered.LOWEST_PRECEDENCE - 1).build())
    //             .call()
    //             // Structured Output im JSON-Format - ignoriert unbekannte Eigenschaften und setzt fehlende auf null
    //             .entity(ClassDescriptionList.class, spec -> spec.validateSchema());

    //     var response = classDescriptions.classDescriptions().stream().map(classDescription -> classDescription.name() + ": " + classDescription.description()).collect(Collectors.joining("\n"));
    //     return Flux.just(response);
    // }

    // public Flux<String> chat(String message) {
    //     ClassDescriptionList classDescriptions = chatClient.prompt(message)
    //             .advisors(
    //                     // StructuredOutputValidationAdvisor für automatische Validierung und Retry
    //                     StructuredOutputValidationAdvisor.builder()
    //                             .outputType(ClassDescriptionList.class)
    //                             // optional, default = 3
    //                             .maxRepeatAttempts(3)
    //                             .build(),
    //                     SimpleLoggerAdvisor.builder().order(Ordered.LOWEST_PRECEDENCE - 1).build()
    //             )
    //             .call()
    //             // Structured Output im JSON-Format
    //             .entity(ClassDescriptionList.class);

    //     var response = classDescriptions.classDescriptions().stream().map(classDescription -> classDescription.name() + ": " + classDescription.description()).collect(Collectors.joining("\n"));
    //     return Flux.just(response);
    // }
}
