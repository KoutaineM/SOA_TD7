package fr.insa.os.inventoryService.model;

import java.util.List;

public record ReservationRequest(Long orderId, List<Item> lines) {
    public record Item(Long articleId, int quantity) {}
}
