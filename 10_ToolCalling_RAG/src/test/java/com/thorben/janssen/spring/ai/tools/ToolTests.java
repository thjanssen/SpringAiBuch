package com.thorben.janssen.spring.ai.tools;

import com.thorben.janssen.spring.ai.tools.order.OrderRepository;
import com.thorben.janssen.spring.ai.tools.order.OrderTool;
import com.thorben.janssen.spring.ai.tools.service.ChatService;
import com.thorben.janssen.spring.ai.tools.time.CurrentDateTool;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.util.UUID;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest
class ToolTests {

    private static final Logger logger = LoggerFactory.getLogger(ToolTests.class);

    @Autowired
    private ChatService chatService;

    @Autowired
    private OrderRepository orderRepository;

    @MockitoSpyBean
    private OrderTool orderTool;

    @MockitoSpyBean
    private CurrentDateTool currentDateTool;

    // Die Frist steht in der Prozessbeschreibung (RAG), das Lieferdatum in der Datenbank (Tool)
    @Test
    void testRevocation_withinPeriod() {
        var response = chat("Kann ich meine Bestellung mit der ID 1001 noch widerrufen? Begründe Deine Antwort kurz und beende sie mit JA oder NEIN.", 1L);

        assertTrue(response.matches("(?s).*\\bJA\\W*"), response);
        assertOrderLoaded(1001L);
    }

    @Test
    void testRevocation_periodExpired() {
        var response = chat("Kann ich meine Bestellung mit der ID 1002 noch widerrufen? Begründe Deine Antwort kurz und beende sie mit JA oder NEIN.", 2L);

        assertTrue(response.matches("(?s).*\\bNEIN\\W*"), response);
        assertOrderLoaded(1002L);
    }

    // Für diese Anfrage enthalten die Prozessbeschreibungen keine Antwort, das LLM muss ein Tool aufrufen
    @Test
    void testCreateOrder() {
        chat("Lege eine Bestellung für Thorben an.", 100L);

        assertEquals(1, orderRepository.findByCustomerId(100L).size());
    }

    // Das LLM kann das Lieferdatum über getOrder oder findOrders abrufen
    private void assertOrderLoaded(Long orderId) {
        var loaded = mockingDetails(orderTool).getInvocations().stream()
                .map(invocation -> invocation.getMethod().getName())
                .anyMatch(name -> name.equals("getOrder") || name.equals("findOrders"));
        assertTrue(loaded, "Die Bestellung " + orderId + " wurde nicht geladen.");
        verify(currentDateTool, atLeastOnce()).getCurrentDate();
    }

    private String chat(String message, Long customerId) {
        var response = chatService.chat(message, UUID.randomUUID(), customerId).collect(Collectors.joining()).block();
        logger.info(response);
        assertNotNull(response);
        return response;
    }
}
