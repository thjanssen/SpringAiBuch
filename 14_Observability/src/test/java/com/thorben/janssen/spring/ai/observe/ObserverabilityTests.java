package com.thorben.janssen.spring.ai.observe;

import com.thorben.janssen.spring.ai.observe.order.OrderRepository;
import com.thorben.janssen.spring.ai.observe.order.OrderStatus;
import com.thorben.janssen.spring.ai.observe.order.OrderTool;
import com.thorben.janssen.spring.ai.observe.service.ChatService;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.Duration;
import java.util.UUID;
import java.util.stream.Collectors;

@SpringBootTest
class ObserverabilityTests {

	private static final Logger logger = LoggerFactory.getLogger(ObserverabilityTests.class);

    @Autowired
    private ChatService chatService;

    @Autowired
    private OrderTool orderTool;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private MeterRegistry meterRegistry;

    @Test
    void test() {
        var conversationId = UUID.randomUUID();
        var question = "Welche Produkte bieten Sie an?";
        var response = chatService.chat(question, conversationId).collect(Collectors.joining()).block();
        logger.info(response);

        Assertions.assertNotNull(response);
        Assertions.assertTrue(response.contains("Bleistift"));
        Assertions.assertTrue(response.contains("Papier"));
        Assertions.assertTrue(response.contains("Kugelschreiber"));

        // Der Typ total enthält bereits die Summe der Input- und Output-Token
        var total = getTokenUsage("total");
        Assertions.assertTrue(total > 0);
        Assertions.assertEquals(total, getTokenUsage("input") + getTokenUsage("output"));

        // Beim Streaming wird die Observation des ChatClients erst nach dem letzten Textteil beendet
        Awaitility.await().atMost(Duration.ofSeconds(5)).untilAsserted(() ->
                Assertions.assertTrue(meterRegistry.get("spring.ai.chat.client").timer().count() > 0));
        Assertions.assertTrue(meterRegistry.get("spring.ai.tool").tag("spring.ai.tool.definition.name", "getProducts").timer().count() > 0);
        Assertions.assertTrue(meterRegistry.get("db.vector.client.operation").timer().count() > 0);

        // Benötigt management.metrics.observations.include-active-long-task-timer=true
        Assertions.assertNotNull(meterRegistry.get("gen_ai.client.operation.active").longTaskTimer());
    }

    @Test
    void testOrderMetrics() {
        var order = orderTool.createOrder("Thorben");
        orderTool.addOrderPosition(order.getId(), "Bleistift", 1);
        orderTool.addOrderPosition(order.getId(), "Papier", 2);

        Assertions.assertTrue(orderTool.placeOrder(order.getId()));

        Assertions.assertEquals(OrderStatus.PLACED, orderRepository.findById(order.getId()).get().getOrderStatus());
        Assertions.assertEquals(1, meterRegistry.get("order.management").tag("order.status", "placed").timer().count());
        Assertions.assertEquals(2, meterRegistry.get("order.numOrderPositions").summary().totalAmount());
    }

    @Test
    void testAddOrderPosition_productNotAvailable() {
        var order = orderTool.createOrder("Thorben");

        Assertions.assertThrows(IllegalArgumentException.class, () -> orderTool.addOrderPosition(order.getId(), "Radiergummi", 1));
    }

    private double getTokenUsage(String tokenType) {
        return meterRegistry.get("gen_ai.client.token.usage").tag("gen_ai.token.type", tokenType)
                .counters().stream().mapToDouble(Counter::count).sum();
    }

}
