package com.thorben.janssen.spring.ai.agents.agent;

import com.thorben.janssen.spring.ai.agents.a2a.RemoteAgentTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.session.SessionService;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;

/**
 * Agent 1: Chattet mit dem Kunden.
 * <p>
 * Der Agent hat keinen direkten Zugriff auf Produkt- oder Bestelldaten. Er führt das Gespräch, verwaltet
 * den Chatverlauf und delegiert Aufgaben per A2A-Protokoll an die anderen Agenten (Bestell-Agent und Produktberater-Agent).
 */
@Service
public class ChatAgent {

    private final ChatClient chatClient;

    // Der Systemprompt liegt in einer eigenen Datei, damit er ohne Änderung am Code angepasst werden kann,
    // z.B. wenn ein Agent hinzukommt oder sich die Fähigkeiten eines Agenten ändern.
    public ChatAgent(ChatClient.Builder chatClientBuilder,
                     SessionService sessionService,
                     RemoteAgentTools remoteAgentTools,
                     @Value("classpath:/prompts/system.txt") Resource systemPrompt) {
        this.chatClient = chatClientBuilder
                .defaultSystem(systemPrompt, StandardCharsets.UTF_8)
                .defaultAdvisors(SimpleLoggerAdvisor.builder().build())
                .defaultAdvisors(SessionAdvisors.builder(sessionService).build())
                // Die anderen Agenten stehen diesem Agenten als Tools zur Verfügung. Ein Tool-Aufruf ist ein A2A-Aufruf.
                .defaultTools(remoteAgentTools)
                .build();
    }

    public Flux<String> chat(String message, UUID conversationId) {
        return chatClient.prompt(message)
                .advisors(SessionAdvisors.session(conversationId.toString()))
                // Die Tools geben die Session-ID als A2A-Kontext-ID an die anderen Agenten weiter
                .toolContext(Map.of(RemoteAgentTools.SESSION_ID, conversationId.toString()))
                .stream()
                .content();
    }
}
