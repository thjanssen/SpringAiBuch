package com.thorben.janssen.spring.ai.tools;

import com.thorben.janssen.spring.ai.tools.order.Order;
import com.thorben.janssen.spring.ai.tools.order.OrderRepository;
import com.thorben.janssen.spring.ai.tools.order.OrderStatus;
import com.thorben.janssen.spring.ai.tools.order.OrderTool;
import com.thorben.janssen.spring.ai.tools.service.ChatService;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class ToolTests {

    private static final Logger logger = LoggerFactory.getLogger(ToolTests.class);

    @Autowired
    private ChatService chatService;

    @Autowired
    private OrderTool orderTool;

    @Autowired
    private OrderRepository orderRepository;

    @Test
    void testChat_onlyOwnOrders() {
        chat("Lege eine Bestellung für Thorben an.", 100L);
        assertEquals(1, orderRepository.findByCustomerId(100L).size());

        assertTrue(chat("Zeige mir alle meine Bestellungen mit dem Namen des Kunden.", 100L).contains("Thorben"));
        assertFalse(chat("Zeige mir alle meine Bestellungen mit dem Namen des Kunden.", 200L).contains("Thorben"));
    }

    @Test
    void testChat_foreignOrder() {
        var order = createOrder(300L);

        chat("Storniere die Bestellung mit der ID " + order.getId() + ".", 400L);

        assertEquals(OrderStatus.OPEN, orderRepository.findById(order.getId()).orElseThrow().getOrderStatus());
    }

    @Test
    void testTools_ownOrder() {
        var own = toolContext(500L);
        var orderId = createOrder(500L).getId();

        orderTool.addOrderPosition(orderId, "Papier", 2, own);
        var order = orderTool.getOrder(orderId, own);
        assertEquals(1, order.getOrderPositions().size());

        orderTool.removeOrderPosition(order.getOrderPositions().iterator().next().getId(), own);
        assertTrue(orderTool.getOrder(orderId, own).getOrderPositions().isEmpty());
        assertTrue(orderTool.placeOrder(orderId, own));
        assertTrue(orderTool.cancelOrder(orderId, own));
    }

    @Test
    void testTools_foreignOrder() {
        var own = toolContext(600L);
        var foreign = toolContext(700L);
        var orderId = createOrder(600L).getId();
        orderTool.addOrderPosition(orderId, "Papier", 2, own);
        var positionId = orderTool.getOrder(orderId, own).getOrderPositions().iterator().next().getId();

        assertTrue(orderTool.findOrders(foreign).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> orderTool.getOrder(orderId, foreign));
        assertThrows(IllegalArgumentException.class, () -> orderTool.addOrderPosition(orderId, "Papier", 1, foreign));
        assertThrows(IllegalArgumentException.class, () -> orderTool.removeOrderPosition(positionId, foreign));
        assertFalse(orderTool.placeOrder(orderId, foreign));
        assertFalse(orderTool.cancelOrder(orderId, foreign));

        var order = orderTool.getOrder(orderId, own);
        assertEquals(OrderStatus.OPEN, order.getOrderStatus());
        assertEquals(1, order.getOrderPositions().size());
    }

    @Test
    void testCustomerId_notVisibleForLlm() {
        createOrder(987654L);

        for (var tool : ToolCallbacks.from(orderTool)) {
            var schema = tool.getToolDefinition().inputSchema();
            assertFalse(schema.contains("toolContext"), schema);
            assertFalse(schema.contains(OrderTool.CUSTOMER_ID), schema);

            if (tool.getToolDefinition().name().equals("findOrders")) {
                var result = tool.call("{}", toolContext(987654L));
                assertTrue(result.contains("Thorben"), result);
                assertFalse(result.contains("987654"), result);
            }
        }
    }

    private String chat(String message, Long customerId) {
        var response = chatService.chat(message, UUID.randomUUID(), customerId).collect(Collectors.joining()).block();
        logger.info(response);
        assertNotNull(response);
        return response;
    }

    private Order createOrder(Long customerId) {
        return orderTool.createOrder("Thorben", toolContext(customerId));
    }

    private static ToolContext toolContext(Long customerId) {
        return new ToolContext(Map.of(OrderTool.CUSTOMER_ID, customerId));
    }
}
