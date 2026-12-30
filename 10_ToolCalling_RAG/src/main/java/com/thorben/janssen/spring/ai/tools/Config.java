package com.thorben.janssen.spring.ai.tools;

import com.thorben.janssen.spring.ai.tools.order.AvailabilityCheckInput;
import com.thorben.janssen.spring.ai.tools.order.ProductAvailabilityCheck;
import com.thorben.janssen.spring.ai.tools.order.ProductTool;
import org.springframework.ai.session.InMemorySessionRepository;
import org.springframework.ai.session.SessionRepository;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.function.FunctionToolCallback;
import org.springframework.ai.tool.metadata.ToolMetadata;
import org.springframework.ai.tool.method.MethodToolCallback;
import org.springframework.ai.tool.support.ToolDefinitions;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.ReflectionUtils;

@Configuration
public class Config {

    @Bean
    ToolCallback getProductsTool(ProductTool productTool) {
        var method = ReflectionUtils.findMethod(ProductTool.class, "getProducts");
        return MethodToolCallback.builder()
                .toolDefinition(ToolDefinitions.builder(method)
                        .description("Erhalte alle angebotenen Produkte.")
                        .build())
                .toolMethod(method)
                .toolObject(productTool)
                .toolMetadata(ToolMetadata.builder()
                    // Dies entspricht den Standardwerten
                    .returnDirect(false)
                    .requiresConfirmation(false)
                    .build())
                .build();
    }

    @Bean
    ToolCallback checkProductAvailabilityTool(ProductAvailabilityCheck productAvailabilityCheck) {
        return FunctionToolCallback
                .builder("checkProductAvailability", productAvailabilityCheck)
                .description("Prüft die Verfügbarkeit eines Produktes.")
                .inputType(AvailabilityCheckInput.class)
                .toolMetadata(ToolMetadata.builder()
                    // Dies entspricht den Standardwerten
                    .returnDirect(false)
                    .requiresConfirmation(false)
                    .build())
                .build();
    }

    @Bean
    SessionRepository sessionRepository() {
        return InMemorySessionRepository.builder().build();
    }

}
