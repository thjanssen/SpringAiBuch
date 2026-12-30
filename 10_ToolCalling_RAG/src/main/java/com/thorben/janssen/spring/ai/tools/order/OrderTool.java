package com.thorben.janssen.spring.ai.tools.order;

import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Component
@Transactional
public class OrderTool {

    public static final String CUSTOMER_ID = "customerId";

    private final OrderRepository orderRepository;
    private final OrderPositionRepository orderPositionRepository;

    public OrderTool(OrderRepository orderRepository, OrderPositionRepository orderPositionRepository) {
        this.orderRepository = orderRepository;
        this.orderPositionRepository = orderPositionRepository;
    }

    @Tool(description = "Erhalte alle Bestellungen des aktuellen Kunden")
    public List<Order> findOrders(ToolContext toolContext) {
        var customerId = getCustomerId(toolContext);
        return orderRepository.findByCustomerId(customerId);
    }

    @Tool(description = "Lade Informationen zu der Bestellung mit der übergebenen ID. Dazu gehören der Name des Kunden, der Status, das Bestell- und das Lieferdatum sowie eine Liste der Bestellpositionen.")
    public Order getOrder(@ToolParam(description = "Die ID der Bestellung") Long orderId, ToolContext toolContext) {
        var order = orderRepository.findOrderWithItems(orderId, getCustomerId(toolContext));
        if (order == null) {
            throw orderNotFound(orderId);
        }
        return order;
    }

    @Tool(description = "Storniere die Bestellung")
    public boolean cancelOrder(@ToolParam(description = "Die ID der Bestellung") Long orderId, ToolContext toolContext) {
        return orderRepository.findByIdAndCustomerId(orderId, getCustomerId(toolContext))
                .map(order -> {
                    order.setOrderStatus(OrderStatus.CANCELLED);
                    return true;
                })
                .orElse(false);
    }

    @Tool(name = "createOrder", description = "Lege eine neue Bestellung an und gib sie zurück.")
    public Order createOrder(String customer, ToolContext toolContext) {
        var order = new Order();
        order.setCustomerId(getCustomerId(toolContext));
        order.setCustomerName(customer);
        order.setOrderStatus(OrderStatus.OPEN);
        orderRepository.save(order);
        return order;
    }

    @Tool(description = "Schließt die Bestellung ab. Eine abgeschlossene Bestellung kann nicht mehr storniert werden.")
    public boolean placeOrder(@ToolParam(description = "Die ID der Bestellung") Long orderId, ToolContext toolContext) {
        return orderRepository.findByIdAndCustomerId(orderId, getCustomerId(toolContext))
                .map(order -> {
                    order.setOrderStatus(OrderStatus.PLACED);
                    order.setOrderDate(LocalDate.now());
                    return true;
                })
                .orElse(false);
    }

    @Tool(description = "Fügt eine Bestellposition mit einem Produkt und der gewünschten Anzahl zu der Bestellung mit der übergebenen ID hinzu.")
    public Order addOrderPosition(
            @ToolParam(description = "Die ID der Bestellung.") Long orderId,
            @ToolParam(description = "Der Name des gewünschten Produkts.") String product,
            @ToolParam(description = "Die gewünschte Anzahl des Produkts.") int quantity,
            ToolContext toolContext) {
        if (!new ProductAvailabilityCheck(new ProductTool()).apply(new AvailabilityCheckInput(product)).isAvailable()) {
            throw new IllegalArgumentException(String.format("Das Produkt %s ist nicht verfügbar.", product));
        }

        var order = orderRepository.findByIdAndCustomerId(orderId, getCustomerId(toolContext))
                .orElseThrow(() -> orderNotFound(orderId));

        var orderPosition = new OrderPosition();
        orderPosition.setProduct(product);
        orderPosition.setQuantity(quantity);
        orderPosition.setOrder(order);
        orderPositionRepository.save(orderPosition);

        order.getOrderPositions().add(orderPosition);

        return order;
    }

    @Tool(description = "Löscht eine Bestellposition")
    public Order removeOrderPosition(
            @ToolParam(description = "Die ID der zu löschenden Bestellposition") Long positionId,
            ToolContext toolContext) {
        var orderPosition = orderPositionRepository.findByIdAndOrderCustomerId(positionId, getCustomerId(toolContext))
                .orElseThrow(() -> new IllegalArgumentException(String.format("Es gibt keine Bestellposition mit der ID %d.", positionId)));
        var order = orderPosition.getOrder();
        order.getOrderPositions().remove(orderPosition);
        orderPositionRepository.delete(orderPosition);

        return order;
    }

    private static Long getCustomerId(ToolContext toolContext) {
        var customerId = (Long) toolContext.getContext().get(CUSTOMER_ID);
        if (customerId == null) {
            throw new IllegalStateException("Der ToolContext enthält keine Kunden-ID.");
        }
        return customerId;
    }

    // Die Meldung unterscheidet nicht, ob die Bestellung fehlt oder einem anderen Kunden gehört
    private static IllegalArgumentException orderNotFound(Long orderId) {
        return new IllegalArgumentException(String.format("Es gibt keine Bestellung mit der ID %d.", orderId));
    }
}
