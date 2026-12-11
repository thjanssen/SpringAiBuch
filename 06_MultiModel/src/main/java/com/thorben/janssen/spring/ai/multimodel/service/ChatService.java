package com.thorben.janssen.spring.ai.multimodel.service;

import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.audio.tts.DefaultTextToSpeechOptions;
import org.springframework.ai.audio.tts.TextToSpeechModel;
import org.springframework.ai.audio.tts.TextToSpeechPrompt;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.evaluation.RelevancyEvaluator;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.evaluation.EvaluationRequest;
import org.springframework.ai.moderation.ModerationModel;
import org.springframework.ai.moderation.ModerationPrompt;
import org.springframework.ai.moderation.ModerationResult;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service
public class ChatService {

    private static final Logger logger = LoggerFactory.getLogger(ChatService.class);

    private final ModerationModel moderationModel;
    private final ChatClient chatClient;
    private final ChatClient.Builder relevancyCheckChatClientBuilder;
    private final TextToSpeechModel speechModel;

    public ChatService(ModerationModel moderationModel,
                    @Qualifier("general-ChatClient") ChatClient.Builder generalChatClientBuilder,
                    @Qualifier("relevancyCheck-ChatClient") ChatClient.Builder relevancyCheckChatClientBuilder,
                    TextToSpeechModel speechModel) {
        this.moderationModel = moderationModel;
        this.chatClient = generalChatClientBuilder
                .defaultAdvisors(SimpleLoggerAdvisor.builder().build())
                .build();
        this.relevancyCheckChatClientBuilder = relevancyCheckChatClientBuilder;
        this.speechModel = speechModel;
    }

    public AiResponse chat(String message) {
        logger.debug("Moderiere die Anfrage");
        var moderationResponse = this.moderationModel.call(new ModerationPrompt(message));
        for (ModerationResult result : moderationResponse.getResult().getOutput().getResults()) {
            if (result.isFlagged()) {
                return new AiResponse("Anfrage durch Moderation blockiert.");
            }
        }

        boolean isRelevant;
        int attempts = 0;
        String request = message;
        String response;
        // Führe bis zu 3 Versuche durch, um eine relevante Antwort zu generieren
        do {
            attempts++;

            logger.debug("Erzeuge die Antwort");
            response = chatClient.prompt(request).stream().content().collect(Collectors.joining()).block();

            logger.debug("Prüfe Relevanz der Antwort");
            var evaluator = RelevancyEvaluator.builder()
                .chatClientBuilder(relevancyCheckChatClientBuilder)
                .promptTemplate(new PromptTemplate("""
                    Prüfe, ob die Antwort die gestellte Frage beantwortet.
                    Antworte ausschließlich mit YES oder NO.

                    Frage:
                    {query}

                    Antwort:
                    {response}
                    """))
                .build();
            var evalRequest = new EvaluationRequest(message, response);
            var evalResponse = evaluator.evaluate(evalRequest);
            isRelevant = evalResponse.isPass();
            if (!isRelevant) {
                request = message.concat("\nDeine vorherige Antwort war nicht relevant. Stelle sicher, dass deine Antwort die gestellte Frage beantwortet. Vorherige Antwort: ")
                        .concat(response);
            }
        } while (!isRelevant && attempts < 3);

        if (!isRelevant) {
            logger.debug("Verarbeitung nach 3 Versuchen abgebrochen.");
            return new AiResponse("Entschuldigung, ich konnte keine relevante Antwort auf deine Frage generieren. Bitte versuche es erneut...");
        }

        logger.debug("Erzeuge Audioausgabe");
        var speechPrompt = new TextToSpeechPrompt(response,
                DefaultTextToSpeechOptions.builder()
                        .voice("shimmer")
                        .format("mp3")
                        .build());
        byte[] audio = speechModel.call(speechPrompt).getResult().getOutput();

        return new AiResponse(response, null, audio);
    }
}
