package com.thorben.janssen.spring.ai.observe.service;

import com.thorben.janssen.spring.ai.observe.order.OrderTool;
import com.thorben.janssen.spring.ai.observe.order.ProductTool;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.rag.advisor.RetrievalAugmentationAdvisor;
import org.springframework.ai.rag.generation.augmentation.ContextualQueryAugmenter;
import org.springframework.ai.rag.retrieval.search.VectorStoreDocumentRetriever;
import org.springframework.ai.session.SessionService;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.UUID;

@Service
public class ChatService {

    private static final String SYSTEM_PROMPT = "Du bist ein freundlicher Support Mitarbeiter, der die Kunden bei Servicefragen zu ihren Bestellungen unterstützt.";

    private static final PromptTemplate RAG_PROMPT_TEMPLATE = new PromptTemplate("""
            Nachfolgend findest Du Kontextinformationen.

            ---------------------
            {context}
            ---------------------

            Die Kontextinformationen beschreiben Geschäftsprozesse und ihre Regeln. Halte Dich an diese Regeln, wenn sie für die Anfrage relevant sind.
            Verwende die bereitgestellten Tools, um fehlende Informationen abzurufen oder Aktionen auszuführen.
            Wenn Du die Anfrage weder mit den Kontextinformationen noch mit den Tools beantworten kannst, sage, dass Du die Antwort nicht kennst.

            Anfrage: {query}

            Antwort:
            """);

    private final ChatClient chatClient;

    public ChatService(ChatClient.Builder chatClientBuilder, SessionService sessionService, VectorStore vectorStore, OrderTool orderTools, ProductTool productTools) {
        this.chatClient = chatClientBuilder
                .defaultAdvisors(SessionAdvisors.builder(sessionService).build())
                .defaultAdvisors(
                        SimpleLoggerAdvisor.builder().build(),
                        RetrievalAugmentationAdvisor.builder()
                                .documentRetriever(VectorStoreDocumentRetriever.builder().similarityThreshold(0.0d).filterExpression(new FilterExpressionBuilder().eq("topic", "process descriptions").build()).vectorStore(vectorStore).build())
                                .queryAugmenter(ContextualQueryAugmenter.builder().allowEmptyContext(true).promptTemplate(RAG_PROMPT_TEMPLATE).build())
                                .build()
                )
                .defaultSystem(SYSTEM_PROMPT)
                .defaultTools(productTools, orderTools)
                .build();
    }

    public Flux<String> chat(String message, UUID conversationId) {
        return chatClient.prompt(message)
                .advisors(SessionAdvisors.session(conversationId.toString()))
                .stream()
                .content();
    }
}
