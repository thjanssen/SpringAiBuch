package com.thorben.janssen.spring.ai.observe.order;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ProductTool {

    private static final List<String> products = List.of("Bleistift", "Papier", "Kugelschreiber");

    @Tool(name = "getProducts", description = "Erhalte alle verfügbaren Produkte")
    public List<String> getProducts() {
        return products;
    }

    @Tool(name = "checkProductAvailability", description = "Prüfe, ob ein Produkt verfügbar ist")
    public boolean checkProductAvailability(@ToolParam(description = "Der Name des Produkts") String product) {
        return products.contains(product);
    }
}
