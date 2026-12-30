package com.thorben.janssen.spring.ai.rag.service;

import com.thorben.janssen.spring.ai.rag.order.OrderTool;
import com.thorben.janssen.spring.ai.rag.processes.ProcessDescriptionTool;
import com.thorben.janssen.spring.ai.rag.time.CurrentDateTool;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

@Service
public class ChatService {

    private static final String SYSTEM_PROMPT = """
            Du bist ein freundlicher Support Mitarbeiter, der die Kunden bei Servicefragen zu ihren Bestellungen unterstützt.
            Die Regeln für Bestellungen, Widerrufe und Rücksendungen stehen in den Prozessbeschreibungen. Prüfe sie, bevor Du eine Frage dazu beantwortest, und triff keine Annahmen.
            Verwende die bereitgestellten Tools, um fehlende Informationen, z.B. das aktuelle Datum, abzurufen.
            Berechne bei Fristen zuerst das Datum, an dem die Frist endet, und vergleiche es mit dem aktuellen Datum. Antworte erst danach.
            """;

    private final ChatClient chatClient;

    public ChatService(ChatClient.Builder chatClientBuilder,
                       ProcessDescriptionTool processDescriptionTool,
                       OrderTool orderTool,
                       CurrentDateTool currentDateTool) {
        this.chatClient = chatClientBuilder
                .defaultAdvisors(
                    SimpleLoggerAdvisor.builder().build()
                )
        .defaultSystem(SYSTEM_PROMPT)
        .defaultTools(processDescriptionTool, orderTool, currentDateTool)
        .build();
    }

    public Flux<String> chat(String message) {
        return chatClient.prompt(message)
                .stream()
                .content();
    }
}
