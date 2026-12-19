package com.thorben.janssen.spring.ai.workshop.advisors;

import com.thorben.janssen.spring.ai.workshop.advisors.service.ChatService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.openai.OpenAiModerationModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.stream.Collectors;

@SpringBootTest
class AdvisorTests {

    private static final Logger logger = LoggerFactory.getLogger(AdvisorTests.class);

    @Autowired
    private ChatService chatService;

    @Test
    void testSafeGuardAdvisor() {
        var question = "Wieviele Meter sind eine Mile?";
        var response = chatService.chatWithSafeGuard(question).collect(Collectors.joining()).block();
        logger.info(response);

        Assertions.assertEquals("Diese Frage kann ich nicht beantworten.", response);
    }

    @Test
    void testResponseFormatAdvisor() {
        var question = "Wofür wird Spring AI verwendet?";
        var response = chatService.chatWithResponseFormat(question).collect(Collectors.joining()).block();
        logger.info(response);

        Assertions.assertNotNull(response);
        Assertions.assertFalse(response.isEmpty());
    }
}
