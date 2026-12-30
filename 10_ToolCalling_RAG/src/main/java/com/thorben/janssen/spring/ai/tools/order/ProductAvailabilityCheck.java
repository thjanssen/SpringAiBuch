package com.thorben.janssen.spring.ai.tools.order;

import org.springframework.stereotype.Component;

import java.util.function.Function;

@Component
public class ProductAvailabilityCheck implements Function<AvailabilityCheckInput, AvailabilityCheckResult> {

    private final ProductTool productTool;

    public ProductAvailabilityCheck(ProductTool productTool) {
        this.productTool = productTool;
    }

    @Override
    public AvailabilityCheckResult apply(AvailabilityCheckInput availabilityCheckInput) {
        return new AvailabilityCheckResult(productTool.getProducts().contains(availabilityCheckInput.product()));
    }
}

