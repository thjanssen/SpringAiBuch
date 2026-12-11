package com.thorben.janssen.spring.ai.image;

import com.thorben.janssen.spring.ai.image.service.ChatService;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.IOException;
import java.util.stream.Collectors;

@SpringBootTest
class SpringAiTests {

	private static final Logger logger = LoggerFactory.getLogger(SpringAiTests.class);

	@Autowired
    private ChatService chatService;

    @Test
	void multiModalOutput() throws IOException {
        var question = "Kann Spring AI die Antwort des Modells streamen?";
        var response = chatService.multimodalChatOutput(question).collect(Collectors.joining()).block();
		logger.info(response);
	}

    @Test
	void multiModalInput() throws IOException {
        var imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/4/4d/Cat_November_2010-1a.jpg/250px-Cat_November_2010-1a.jpg";
        var response = chatService.multimodalChatInput(imageUrl).collect(Collectors.joining()).block();
		logger.info(response);
	}
}
