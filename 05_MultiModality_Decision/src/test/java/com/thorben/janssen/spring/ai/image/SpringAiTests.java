package com.thorben.janssen.spring.ai.image;

import com.thorben.janssen.spring.ai.image.service.ChatService;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.stream.Collectors;

@SpringBootTest
class SpringAiTests {

	private static final Logger logger = LoggerFactory.getLogger(SpringAiTests.class);

	@Autowired
    private ChatService chatService;

	@Test
	void test()  {
        var question = "Ich möchte mein Audio mit einem TranscriptionModel transkribieren. Wie mache ich das?";
        var response = chatService.chat(question).collect(Collectors.joining()).block();
		logger.info(response);
	}

    @Test
	void test2()  {
        var question = "Ich möchte einen Erdbeerkuchen backen. Welche Zutaten brauche ich dafür?";
        var response = chatService.chat(question).collect(Collectors.joining()).block();
		logger.info(response);
	}

    @Test
	void test3()  {
        var question = "Ich versuche seit 3 Stunden diese Abfrage in mein JpaRepository einzubauen und immer schlägt sie fehl.";
        var response = chatService.chat(question).collect(Collectors.joining()).block();
		logger.info(response);
	}
}
