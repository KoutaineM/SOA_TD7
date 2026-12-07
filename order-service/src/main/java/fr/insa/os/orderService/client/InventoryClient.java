package fr.insa.os.orderService.client;

import java.util.List;
import java.util.Map;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(name = "inventory-service")
public interface InventoryClient {

    record Item(Long articleId, int quantity) {}
    record ReservationRequest(Long orderId, List<Item> lines) {}

    @PostMapping("/inventory/reserve")
    Map<String, String> reserve(@RequestBody ReservationRequest request);

    @GetMapping("/inventory/articles/{id}/check")
    Map<String, Object> check(@PathVariable("id") Long id, @RequestParam("quantity") int quantity);
}
