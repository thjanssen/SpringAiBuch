package com.thorben.janssen.spring.ai.rag;

import com.thorben.janssen.spring.ai.rag.order.OrderRepository;
import com.thorben.janssen.spring.ai.rag.order.OrderTool;
import com.thorben.janssen.spring.ai.rag.processes.ProcessDescriptionTool;
import com.thorben.janssen.spring.ai.rag.service.ChatService;
import com.thorben.janssen.spring.ai.rag.time.CurrentDateTool;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@SpringBootTest
class AgenticRAGTests {

    private static final Logger logger = LoggerFactory.getLogger(AgenticRAGTests.class);

    @Autowired
    private ChatService chatService;

    @Autowired
    private OrderRepository orderRepository;

    @MockitoSpyBean
    private ProcessDescriptionTool processDescriptionTool;

    @MockitoSpyBean
    private OrderTool orderTool;

    @MockitoSpyBean
    private CurrentDateTool currentDateTool;

    // Alle benötigten Informationen stehen in der Prozessbeschreibung
    @Test
    void testDocumentRetrieval() {
        var response = chat("Ich habe meine Bestellung vor 8 Tagen erhalten. Kann ich sie zurücksenden? Begründe Deine Antwort kurz und beende sie mit JA oder NEIN.");

        assertAnswer("JA", response);
        verify(processDescriptionTool, atLeastOnce()).searchProcessDescriptions(anyString());
    }

    // Die Frist steht in der Prozessbeschreibung (Vector Store), das Lieferdatum in der relationalen Datenbank
    @Test
    void testRevocation_withinPeriod() {
        var response = askForRevocation(1001L);

        assertAnswer("JA", response);
        assertInformationRetrieved(1001L);
        verify(currentDateTool, atLeastOnce()).getCurrentDate();
    }

    @Test
    void testRevocation_periodExpired() {
        var response = askForRevocation(1002L);

        assertAnswer("NEIN", response);
        assertInformationRetrieved(1002L);
        verify(currentDateTool, atLeastOnce()).getCurrentDate();
    }

    // Ein Widerruf ist laut Prozessbeschreibung erst nach der Auslieferung möglich
    @Test
    void testRevocation_notDelivered() {
        var response = askForRevocation(1003L);

        assertAnswer("NEIN", response);
        assertInformationRetrieved(1003L);
    }

    // Für diese Anfrage benötigt das LLM keine Prozessbeschreibung
    @Test
    void testCreateOrder() {
        chat("Mein Name ist Julia und ich möchte 1 Bleistift kaufen.");

        var orders = orderRepository.findByCustomerName("Julia");
        assertEquals(1, orders.size());
        assertEquals(1, orders.getFirst().getOrderPositions().size());
    }

    private String askForRevocation(Long orderId) {
        return chat("Kann ich die Bestellung mit der Nr. " + orderId + " widerrufen? Begründe Deine Antwort kurz und beende sie mit JA oder NEIN.");
    }

    private String chat(String message) {
        var response = chatService.chat(message).collect(Collectors.joining()).block();
        logger.info(response);
        assertNotNull(response);
        return response;
    }

    private void assertAnswer(String expected, String response) {
        assertTrue(response.matches("(?s).*\\b" + expected + "\\W*"), response);
    }

    private void assertInformationRetrieved(Long orderId) {
        verify(orderTool, atLeastOnce()).getOrder(orderId);
        verify(processDescriptionTool, atLeastOnce()).searchProcessDescriptions(anyString());
    }
}
