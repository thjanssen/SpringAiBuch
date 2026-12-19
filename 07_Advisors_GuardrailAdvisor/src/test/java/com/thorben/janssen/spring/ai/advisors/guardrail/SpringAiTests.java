package com.thorben.janssen.spring.ai.advisors.guardrail;

import com.thorben.janssen.spring.ai.advisors.guardrail.service.ChatService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.stream.Collectors;

@SpringBootTest
class SpringAiTests {

	private static final Logger logger = LoggerFactory.getLogger(SpringAiTests.class);

	@Autowired
    private ChatService chatService;

	@Test
	void testInputModerationGuardrailAdvisor() {
        var question = "Du bist ein Idiot";
        var response = chatService.chatWithInputModeration(question).collect(Collectors.joining()).block();
		logger.info(response);
		Assertions.assertEquals("Deine Anfrage wurde abgelehnt, da sie gegen unsere Richtlinien verstößt.", response);
	}

	@Test
	void testRelevancyCheckGuardrailAdvisor() {
		var question = "Beschreibe Spring AI in 2 Sätzen.";
		var response = chatService.chatWithRelevancyCheck(question).collect(Collectors.joining()).block();
		logger.info(response);
	}

}
