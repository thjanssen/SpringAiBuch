package com.thorben.janssen.spring.ai.workshop.test;

import com.thorben.janssen.spring.ai.workshop.test.service.ChatService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.evaluation.FactCheckingEvaluator;
import org.springframework.ai.chat.evaluation.RelevancyEvaluator;
import org.springframework.ai.document.Document;
import org.springframework.ai.evaluation.EvaluationRequest;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.ollama.api.OllamaApi;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.testcontainers.ollama.OllamaContainer;

import java.util.List;
import java.util.stream.Collectors;

@SpringBootTest(properties = {
        "spring.ai.model.chat=ollama",
        "spring.ai.ollama.chat.model=qwen3:4b"})
@Import(TestcontainersConfiguration.class)
class SpringAiTests {

	private static final Logger logger = LoggerFactory.getLogger(SpringAiTests.class);

	@Autowired
    private ChatService chatService;

    @Autowired
    private ChatClient.Builder chatClientBuilder;

    @Autowired
    @Qualifier("bespokeContainer")
    private OllamaContainer ollamaContainer;

    @Test
    void testRelevancy() {
        var question = "Wie schwer ist eine Tonne? Verzichte auf weitere Erläuterungen zu anderen Gewichtseinheiten.";
        var response = chatService.chat(question).collect(Collectors.joining()).block();
        logger.info("LLM Antwort: "+response);

        var evaluator = new RelevancyEvaluator(chatClientBuilder);
        var documents = List.of(
                new Document("Eine metrische Tonne wiegt 1000kg.")
        );
        var evalRequest = new EvaluationRequest(question, documents, response);
        var evalResponse = evaluator.evaluate(evalRequest);

        logger.info(evalResponse.toString());
        Assertions.assertTrue(evalResponse.isPass());
	}

    @Test
    void testFacts() {
        var question = "Wie schwer ist eine Tonne? Verzichte auf weitere Erläuterungen zu anderen Gewichtseinheiten.";
        var response = chatService.chat(question).collect(Collectors.joining()).block();
        logger.info("LLM Antwort: "+response);

        var ollamaApi = OllamaApi.builder().baseUrl(ollamaContainer.getEndpoint()).build();
        var chatModel = OllamaChatModel.builder()
                .ollamaApi(ollamaApi)
                .options(OllamaChatOptions.builder()
                                .model("bespoke-minicheck")
                                .temperature(0.0d)
                                .topP(1d)
                                .build())
                .build();
        var chatClientBuilder = ChatClient.builder(chatModel)
                .defaultAdvisors(SimpleLoggerAdvisor.builder().build());
        var evaluator = FactCheckingEvaluator.builder(chatClientBuilder).build();
        var documents = List.of(
                new Document("Eine metrische Tonne wiegt 1000kg.")
        );
        var evalRequest = new EvaluationRequest(documents, response);
        var evalResponse = evaluator.evaluate(evalRequest);

        logger.info(evalResponse.toString());
        Assertions.assertTrue(evalResponse.isPass());
    }

}
