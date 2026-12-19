package com.thorben.janssen.spring.ai.advisors.guardrail.advisor;

import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.ai.chat.client.advisor.api.StreamAdvisor;
import org.springframework.ai.chat.client.advisor.api.StreamAdvisorChain;
import org.springframework.ai.chat.evaluation.RelevancyEvaluator;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.GuardrailRefusal;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.evaluation.EvaluationRequest;

import reactor.core.publisher.Flux;

public class RelevancyCheckGuardrailAdvisor implements CallAdvisor, StreamAdvisor {

    private static final Logger logger = LoggerFactory.getLogger(RelevancyCheckGuardrailAdvisor.class);

    private static final String DEFAULT_FAILURE_MESSAGE = "Diese Frage kann ich nicht beantworten.";

    private static final PromptTemplate DEFAULT_RELEVANCY_CHECK_PROMPT_TEMPLATE = new PromptTemplate("""
            Prüfe, ob die Antwort die gestellte Frage beantwortet.
            Antworte ausschließlich mit YES oder NO.

            Frage:
            {query}

            Antwort:
            {response}
            """);

    private final String failureMessage;

    private final ChatClient.Builder chatClientBuilder;

    private final PromptTemplate relevancyCheckPromptTemplate;

    private static final int DEFAULT_MAX_ATTEMPTS = 3;

    private final int maxAttempts;

    public RelevancyCheckGuardrailAdvisor(String failureMessage, ChatClient.Builder chatClientBuilder, PromptTemplate relevancyCheckPromptTemplate, int maxAttempts) {
        this.failureMessage = failureMessage;
        this.chatClientBuilder = chatClientBuilder;
        this.relevancyCheckPromptTemplate = relevancyCheckPromptTemplate;
        this.maxAttempts = maxAttempts;
    }
    
    @Override
    public ChatClientResponse adviseCall(ChatClientRequest chatClientRequest, CallAdvisorChain callAdvisorChain) {
        var request = chatClientRequest;
        boolean isRelevant;
        int attempts = 0;
        ChatClientResponse response;
        do {
            attempts++;
            logger.debug("Relevanztestversuch Nr.: {}", attempts);
            response = callAdvisorChain.copy(this).nextCall(request);
            isRelevant = checkRelevancy(
                    chatClientRequest.prompt().getUserMessage().getText(),
                    response.chatResponse().getResult().getOutput().getText());
            if (!isRelevant) {
                logger.debug("Die Antwort ist nicht relevant.");
                Prompt augmentedPrompt = chatClientRequest.prompt().augmentUserMessage((userMessage) -> {
                    UserMessage.Builder message = userMessage.mutate();
                    String oldMessage = userMessage.getText();
                    return message.text(oldMessage + System.lineSeparator() + "Die vorherige Antwort war nicht relevant. Lies die Frage erneut und stelle sicher, dass die Antwort sie beantwortet. Frage: "+oldMessage).build();
                });
                request = request.mutate().prompt(augmentedPrompt).build();
            }
        } while (!isRelevant && attempts < maxAttempts);
        if (!isRelevant) {
            logger.debug("Die maximale Anzahl an Versuchen wurde überschritten. Relevanzprüfung fehlgeschlagen. Erstelle eine Ablehnung.");
            response = createFailureResponse(chatClientRequest);
        }
        return response;
    }

    private boolean checkRelevancy(String request, String response) {
        var evaluator = RelevancyEvaluator.builder()
                .chatClientBuilder(chatClientBuilder)
                .promptTemplate(relevancyCheckPromptTemplate)
                .build();
        var evalResponse = evaluator.evaluate(new EvaluationRequest(request, response));
        return evalResponse.isPass();
    }

    @Override
    public Flux<ChatClientResponse> adviseStream(ChatClientRequest chatClientRequest,
            StreamAdvisorChain streamAdvisorChain) {
        return Flux.error(new UnsupportedOperationException("Der RelevancyCheckGuardrailAdvisor unterstützt kein Streaming."));
    }

    @Override
    public String getName() {
        return this.getClass().getSimpleName();
    }

    @Override
    public int getOrder() {
        return 0;
    }

    private ChatClientResponse createFailureResponse(ChatClientRequest chatClientRequest) {
        return ChatClientResponse.builder()
                .chatResponse(ChatResponse.builder()
                        .generations(List.of(GuardrailRefusal.generation(this.failureMessage)))
                        .build())
                .context(Map.copyOf(chatClientRequest.context()))
                .build();
    }

    public static Builder builder(ChatClient.Builder chatClientBuilder) {
        return new Builder(chatClientBuilder);
    }

    public static final class Builder {
        private String failureMessage = DEFAULT_FAILURE_MESSAGE;
        private PromptTemplate relevancyCheckPromptTemplate = DEFAULT_RELEVANCY_CHECK_PROMPT_TEMPLATE;
        private final ChatClient.Builder chatClientBuilder;
        private int maxAttempts = DEFAULT_MAX_ATTEMPTS;

        private Builder(ChatClient.Builder chatClientBuilder) {
            this.chatClientBuilder = chatClientBuilder;
        }

        public Builder failureMessage(String failureMessage) {
            this.failureMessage = failureMessage;
            return this;
        }

        public Builder relevancyCheckPromptTemplate(PromptTemplate relevancyCheckPromptTemplate) {
            this.relevancyCheckPromptTemplate = relevancyCheckPromptTemplate;
            return this;
        }

        public Builder maxAttempts(int maxAttempts) {
            this.maxAttempts = maxAttempts;
            return this;
        }

        public RelevancyCheckGuardrailAdvisor build() {
            return new RelevancyCheckGuardrailAdvisor(this.failureMessage, this.chatClientBuilder, this.relevancyCheckPromptTemplate, this.maxAttempts);
        }
    }
}
