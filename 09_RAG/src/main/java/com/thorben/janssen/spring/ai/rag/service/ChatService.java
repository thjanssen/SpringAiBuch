package com.thorben.janssen.spring.ai.rag.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.decision.DecisionModel;
import org.springframework.ai.rag.advisor.RetrievalAugmentationAdvisor;
import org.springframework.ai.rag.generation.augmentation.ContextualQueryAugmenter;
import org.springframework.ai.rag.postretrieval.document.DecisionDocumentReranker;
import org.springframework.ai.rag.preretrieval.query.expansion.MultiQueryExpander;
import org.springframework.ai.rag.preretrieval.query.expansion.QueryExpander;
import org.springframework.ai.rag.preretrieval.query.transformation.CompressionQueryTransformer;
import org.springframework.ai.rag.preretrieval.query.transformation.TranslationQueryTransformer;
import org.springframework.ai.rag.retrieval.join.ConcatenationDocumentJoiner;
import org.springframework.ai.rag.retrieval.join.DocumentJoiner;
import org.springframework.ai.rag.retrieval.search.VectorStoreDocumentRetriever;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

@Service
public class ChatService {

    private static final String SYSTEM_PROMPT = "Du bist ein freundlicher Support Mitarbeiter, der die Kunden bei Servicefragen zu ihren Bestellungen unterstützt.";

    private final ChatClient chatClient;

    public ChatService(ChatClient.Builder chatClientBuilder, VectorStore vectorStore, DecisionModel decisionModel) {
        this.chatClient = chatClientBuilder
                .defaultAdvisors(
                    SimpleLoggerAdvisor.builder().order(Ordered.LOWEST_PRECEDENCE - 1).build(),
                    QuestionAnswerAdvisor.builder(vectorStore)
                            .searchRequest(SearchRequest.builder()
                                                .similarityThreshold(0.6d)
                                                .topK(5)
                                                .filterExpression(new FilterExpressionBuilder().eq("topic", "process descriptions").build()).build())
                            .build()
                //    RetrievalAugmentationAdvisor.builder()
                //             // vor der Suche
                //            .queryTransformers(
                //                    CompressionQueryTransformer.builder().chatClientBuilder(chatClientBuilder.build().mutate()).build(),
                //                    TranslationQueryTransformer.builder().chatClientBuilder(chatClientBuilder.build().mutate()).targetLanguage("german").build()
                //            )
                //            .queryExpander(MultiQueryExpander.builder().chatClientBuilder(chatClientBuilder.build().mutate()).numberOfQueries(3).includeOriginal(true).build())
                //             // Dokumentensuche
                //            .documentRetriever(VectorStoreDocumentRetriever.builder().similarityThreshold(0.6d).filterExpression(new FilterExpressionBuilder().eq("topic", "process descriptions").build()).vectorStore(vectorStore).build())
                //             // Zusammenführung der Dokumente
                //            .documentJoiner(new ConcatenationDocumentJoiner())
                //             // Nachverarbeitung der Dokumente
                //            .documentPostProcessors(DecisionDocumentReranker.builder(decisionModel).topK(2).build())
                //             // Prompterweiterung
                //            .queryAugmenter(ContextualQueryAugmenter.builder().allowEmptyContext(false).build())
                //            .build()
                )
        .defaultSystem(SYSTEM_PROMPT)
        .build();
    }

    public Flux<String> chat(String message) {
        return chatClient.prompt(message).stream().content();
    }
}
