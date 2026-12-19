package com.thorben.janssen.spring.ai.workshop.test;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.containers.DockerModelRunnerContainer;

@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    @Bean
    DockerModelRunnerContainer gemmaContainer() {
        var modelRunnerContainer = new DockerModelRunnerContainer("alpine/socat:1.8.0.1").withModel("ai/gemma3");
        return modelRunnerContainer;
    }

    @Bean
    DynamicPropertyRegistrar properties(DockerModelRunnerContainer modelRunnerContainer) {
        return (registrar) -> {
            registrar.add("spring.ai.openai.base-url", () -> modelRunnerContainer.getOpenAIEndpoint() + "/v1");
            registrar.add("spring.ai.openai.api-key", () -> "ignored");
            registrar.add("spring.ai.openai.chat.model", () -> "ai/gemma3");
        };
    }
}
