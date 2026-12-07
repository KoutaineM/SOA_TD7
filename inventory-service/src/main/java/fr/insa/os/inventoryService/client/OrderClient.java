package fr.insa.os.inventoryService.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "order-service")
public interface OrderClient {
    @PutMapping("/orders/{id}/status")
    void updateStatus(@PathVariable("id") Long id, @RequestParam("status") String status);
}
