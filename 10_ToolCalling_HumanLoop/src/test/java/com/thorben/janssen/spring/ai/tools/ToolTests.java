package com.thorben.janssen.spring.ai.tools;

import com.thorben.janssen.spring.ai.tools.order.OrderTool;
import com.thorben.janssen.spring.ai.tools.order.ProductAvailabilityCheck;
import com.thorben.janssen.spring.ai.tools.order.ProductTool;
import com.thorben.janssen.spring.ai.tools.service.ChatService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;

import java.util.UUID;

@SpringBootTest
class ToolTests {

	private static final Logger logger = LoggerFactory.getLogger(ToolTests.class);

	@Autowired
    private ChatService chatService;

	@MockitoSpyBean
	private OrderTool orderTools;

	@MockitoSpyBean
	private ProductTool productTool;

	@MockitoSpyBean
	private ProductAvailabilityCheck productAvailabilityCheck;

	@Test
	void testHumanInTheLoop_simple() {
		var conversationId = UUID.randomUUID();
		var question = "Lege eine Bestellung für Thorben an.";

		var humanInTheLoopResponse = chatService.chat(question, conversationId);
		logger.info(humanInTheLoopResponse.toString());
		Assertions.assertTrue(humanInTheLoopResponse.toolConfirmationRequired());
		then(orderTools).should(never()).createOrder("Thorben");

		logger.info("Confirm Tool execution");

		humanInTheLoopResponse = chatService.decide(conversationId, true);
		logger.info(humanInTheLoopResponse.toString());
		Assertions.assertFalse(humanInTheLoopResponse.toolConfirmationRequired());
		then(orderTools).should(times(1)).createOrder("Thorben");
	}

	@Test
	void testHumanInTheLoop_multiple() {
		var conversationId = UUID.randomUUID();
		var question = "Lege eine Bestellung für Thorben an.";

		var humanInTheLoopResponse = chatService.chat(question, conversationId);
		logger.info(humanInTheLoopResponse.toString());
		Assertions.assertTrue(humanInTheLoopResponse.toolConfirmationRequired());
		then(orderTools).should(never()).createOrder("Thorben");

		logger.info("Confirm Tool execution");

		humanInTheLoopResponse = chatService.decide(conversationId, true);
		logger.info(humanInTheLoopResponse.toString());
		Assertions.assertFalse(humanInTheLoopResponse.toolConfirmationRequired());
		then(orderTools).should(times(1)).createOrder("Thorben");

		question = "Füge 1 Bleistift hinzu.";

		humanInTheLoopResponse = chatService.chat(question, conversationId);
		logger.info(humanInTheLoopResponse.toString());
		while (humanInTheLoopResponse.toolConfirmationRequired()) {
			humanInTheLoopResponse = chatService.decide(conversationId, true);
			logger.info(humanInTheLoopResponse.toString());
		}

		then(orderTools).should(times(1)).addOrderPosition(anyLong(), eq("Bleistift"), eq(1));
	}

	@Test
	void testHumanInTheLoop_denied() {
		var conversationId = UUID.randomUUID();
		var question = "Lege eine Bestellung für Thorben an.";

		var humanInTheLoopResponse = chatService.chat(question, conversationId);
		logger.info(humanInTheLoopResponse.toString());
		Assertions.assertTrue(humanInTheLoopResponse.toolConfirmationRequired());

		logger.info("Deny Tool execution");

		humanInTheLoopResponse = chatService.decide(conversationId, false);
		logger.info(humanInTheLoopResponse.toString());
		Assertions.assertFalse(humanInTheLoopResponse.toolConfirmationRequired());
		then(orderTools).should(never()).createOrder(any());
	}

	@Test
	void testHumanInTheLoop_readOnlyToolWithoutConfirmation() {
		var conversationId = UUID.randomUUID();

		var humanInTheLoopResponse = chatService.chat("Welche Bestellungen hat der Kunde Thorben?", conversationId);
		logger.info(humanInTheLoopResponse.toString());
		Assertions.assertFalse(humanInTheLoopResponse.toolConfirmationRequired());
		then(orderTools).should(atLeastOnce()).findByCustomer("Thorben");
	}

	@Test
	void testHumanInTheLoop_newMessageDiscardsPendingToolCalls() {
		var conversationId = UUID.randomUUID();

		var humanInTheLoopResponse = chatService.chat("Lege eine Bestellung für Thorben an.", conversationId);
		Assertions.assertTrue(humanInTheLoopResponse.toolConfirmationRequired());

		humanInTheLoopResponse = chatService.chat("Doch nicht. Lege keine Bestellung an und antworte nur mit OK.", conversationId);
		logger.info(humanInTheLoopResponse.toString());
		Assertions.assertFalse(humanInTheLoopResponse.toolConfirmationRequired());

		Assertions.assertThrows(IllegalStateException.class, () -> chatService.decide(conversationId, true));
		then(orderTools).should(never()).createOrder(any());
	}
}
