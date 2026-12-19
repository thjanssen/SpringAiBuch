package com.thorben.janssen.spring.ai.tools.service;

import com.thorben.janssen.spring.ai.tools.order.OrderTool;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.messages.AssistantMessage.ToolCall;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallDecision;
import org.springframework.ai.model.tool.ToolCallDecisions;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.session.SessionService;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Service
public class ChatService {

    private static final Logger logger = LoggerFactory.getLogger(ChatService.class);

    private static final String SYSTEM_PROMPT = """
                    Du bist ein freundlicher Support Mitarbeiter, der die Kunden bei Servicefragen zu ihren Bestellungen unterstützt.
                    """;

    private static final String DENY_MESSAGE = "Der Nutzer hat die Ausführung des Tools abgelehnt.";

    private final ChatClient chatClient;

    private final ToolCallback[] toolCallbacks;
    private final ToolCallingManager toolCallingManager;

    private final Map<UUID, ChatResponse> pausedResponses = new ConcurrentHashMap<>();

    public ChatService(ChatClient.Builder chatClientBuilder,
                       SessionService sessionService,
                       OrderTool orderTools,
                       ToolCallingManager toolCallingManager) {
        this.toolCallbacks = ToolCallbacks.from(orderTools);
        this.toolCallingManager = toolCallingManager;
        this.chatClient = chatClientBuilder
                .defaultAdvisors(
                        SimpleLoggerAdvisor.builder().build())
                .defaultAdvisors(SessionAdvisors.builder(sessionService).build())
                .defaultToolCallbacks(toolCallbacks)
                .defaultSystem(SYSTEM_PROMPT)
                .build();
    }

    public HumanInTheLoopResponse chat(String message, UUID conversationId) {
        // Eine neue Nachricht verwirft Tool-Aufrufe, über die der Nutzer nicht entschieden hat
        pausedResponses.remove(conversationId);

        var response = chatClient.prompt()
                .user(message)
                .advisors(SessionAdvisors.session(conversationId.toString()))
                .call()
                .chatResponse();

        return handleResponse(response, conversationId);
    }

    public HumanInTheLoopResponse decide(UUID conversationId, boolean allowed) {
        // remove stellt sicher, dass die Tools nur einmal ausgeführt werden
        var pausedResponse = pausedResponses.remove(conversationId);
        if (pausedResponse == null) {
            throw new IllegalStateException("Es gibt keine Tool-Aufrufe, die auf eine Entscheidung warten.");
        }

        logger.info("Tool calls allowed: {}", allowed);

        // Spring AI erwartet für jeden Tool-Aufruf der Antwort eine Entscheidung
        var awaitingDecision = ToolCallDecisions.awaitingDecision(pausedResponse);
        var decisions = ToolCallDecisions.toolCallKeys(pausedResponse.getResult().getOutput()).stream()
                .map(key -> allowed || !awaitingDecision.contains(key)
                        ? ToolCallDecision.allow(key)
                        : ToolCallDecision.deny(key, DENY_MESSAGE))
                .toList();

        var chatOptions = ToolCallingChatOptions.builder().toolCallbacks(toolCallbacks).build();
        var toolResult = toolCallingManager.executeToolCalls(
                new Prompt(List.of(), chatOptions), pausedResponse, new ToolCallDecisions(decisions));

        var response = chatClient.prompt()
                .messages(toolResult.conversationHistory().getLast())
                .advisors(SessionAdvisors.session(conversationId.toString()))
                .call()
                .chatResponse();

        return handleResponse(response, conversationId);
    }

    private HumanInTheLoopResponse handleResponse(ChatResponse response, UUID conversationId) {
        var output = response.getResult().getOutput();
        if (!ToolCallDecisions.isAwaitingDecision(response)) {
            return new HumanInTheLoopResponse(output.getText(), false);
        }

        pausedResponses.put(conversationId, response);
        var tools = output.getToolCalls().stream().map(ToolCall::name).collect(Collectors.joining(", "));
        return new HumanInTheLoopResponse(
                String.format("Das LLM möchte folgende Tools ausführen: %s%nAntworte mit Ja, um die Tools auszuführen.", tools),
                true);
    }
}
