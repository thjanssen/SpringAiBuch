package com.thorben.janssen.spring.ai.advisors.guardrail.advisor;

import java.util.List;
import java.util.Map;

import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.ai.chat.client.advisor.api.StreamAdvisor;
import org.springframework.ai.chat.client.advisor.api.StreamAdvisorChain;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.GuardrailRefusal;
import org.springframework.ai.moderation.Categories;
import org.springframework.ai.moderation.ModerationModel;
import org.springframework.ai.moderation.ModerationPrompt;
import org.springframework.ai.moderation.ModerationResponse;
import org.springframework.ai.moderation.ModerationResult;

import reactor.core.publisher.Flux;

public class InputModerationGuardrailAdvisor implements CallAdvisor, StreamAdvisor {

    private static final String DEFAULT_FAILURE_MESSAGE = "Deine Anfrage wurde abgelehnt, da sie gegen unsere Richtlinien verstößt.";

    private final String failureMessage;

    private final ModerationModel moderationModel;

    public InputModerationGuardrailAdvisor(String failureMessage, ModerationModel moderationModel) {
        this.failureMessage = failureMessage;
        this.moderationModel = moderationModel;
    }
    
    @Override
    public ChatClientResponse adviseCall(ChatClientRequest chatClientRequest, CallAdvisorChain callAdvisorChain) {
        ModerationResponse moderationResponse = moderate(chatClientRequest);
        for (ModerationResult result : moderationResponse.getResult().getOutput().getResults()) {
            if (result.isFlagged()) {
                return createFailureResponse(chatClientRequest, result.getCategories());
            }
        }
        return callAdvisorChain.nextCall(chatClientRequest);
    }

    @Override
    public Flux<ChatClientResponse> adviseStream(ChatClientRequest chatClientRequest, StreamAdvisorChain streamAdvisorChain) {
        ModerationResponse moderationResponse = moderate(chatClientRequest);
        for (ModerationResult result : moderationResponse.getResult().getOutput().getResults()) {
            if (result.isFlagged()) {
                return Flux.just(createFailureResponse(chatClientRequest, result.getCategories()));
            }
        }
        return streamAdvisorChain.nextStream(chatClientRequest);
    }

    private ModerationResponse moderate(ChatClientRequest chatClientRequest) {
        return this.moderationModel.call(new ModerationPrompt(chatClientRequest.prompt().getUserMessage().getText()));
    }

    @Override
    public String getName() {
        return this.getClass().getSimpleName();
    }

    @Override
    public int getOrder() {
        return 0;
    }

    private ChatClientResponse createFailureResponse(ChatClientRequest chatClientRequest, Categories categories) {
        chatClientRequest.context().put("moderationResults", categories);
        return ChatClientResponse.builder()
                .chatResponse(ChatResponse.builder()
                        .generations(List.of(GuardrailRefusal.generation(this.failureMessage)))
                        .build())
                .context(Map.copyOf(chatClientRequest.context()))
                .build();
    }

    public static Builder builder(ModerationModel moderationModel) {
        return new Builder(moderationModel);
    }

    public static final class Builder {
        private String failureMessage = DEFAULT_FAILURE_MESSAGE;
        private final ModerationModel moderationModel;

        private Builder(ModerationModel moderationModel) {
            this.moderationModel = moderationModel;
        }

        public Builder failureMessage(String failureMessage) {
            this.failureMessage = failureMessage;
            return this;
        }

        public InputModerationGuardrailAdvisor build() {
            return new InputModerationGuardrailAdvisor(this.failureMessage, this.moderationModel);
        }
    }
}
