package com.thorben.janssen.spring.ai.tools.service;

import com.thorben.janssen.spring.ai.tools.order.OrderTool;
import com.thorben.janssen.spring.ai.tools.time.CurrentDateTool;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.rag.advisor.RetrievalAugmentationAdvisor;
import org.springframework.ai.rag.generation.augmentation.ContextualQueryAugmenter;
import org.springframework.ai.rag.retrieval.search.VectorStoreDocumentRetriever;
import org.springframework.ai.session.SessionService;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.Map;
import java.util.UUID;

@Service
public class ChatService {

    private static final String SYSTEM_PROMPT = """
                    Du bist ein freundlicher Support Mitarbeiter, der die Kunden bei Servicefragen zu ihren Bestellungen unterstützt.
                    """;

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

    public ChatService(ChatClient.Builder chatClientBuilder,
                        SessionService sessionService,
                        VectorStore vectorStore,
                        OrderTool orderTools,
                        CurrentDateTool currentDateTool,
                        ToolCallback getProductsTool,
                        ToolCallback checkProductAvailabilityTool) {
        this.chatClient = chatClientBuilder
                .defaultAdvisors(SimpleLoggerAdvisor.builder().order(Ordered.LOWEST_PRECEDENCE - 1).build())
                .defaultAdvisors(SessionAdvisors.builder(sessionService).build())
                .defaultAdvisors(RetrievalAugmentationAdvisor.builder()
                        .documentRetriever(VectorStoreDocumentRetriever.builder()
                                .vectorStore(vectorStore)
                                .similarityThreshold(0.6d)
                                .filterExpression(new FilterExpressionBuilder().eq("topic", "process descriptions").build())
                                .build())
                        .queryAugmenter(ContextualQueryAugmenter.builder()
                                .promptTemplate(RAG_PROMPT_TEMPLATE)
                                .allowEmptyContext(true)
                                .build())
                        .build())
                .defaultTools(orderTools, currentDateTool, getProductsTool, checkProductAvailabilityTool)
                .defaultSystem(SYSTEM_PROMPT)
                .build();
    }

    public Flux<String> chat(String message, UUID conversationId, Long customerId) {
        var response = chatClient.prompt(message)
                .toolContext(Map.of(OrderTool.CUSTOMER_ID, customerId))
                .advisors(SessionAdvisors.session(conversationId.toString()))
                .call();

        return Flux.just(response.content());
    }
}
