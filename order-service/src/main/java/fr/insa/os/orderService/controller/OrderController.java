package fr.insa.os.orderService.controller;

import fr.insa.os.orderService.client.*;
import fr.insa.os.orderService.model.*;
import fr.insa.os.orderService.repository.OrderRepository;
import feign.FeignException;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/orders")
public class OrderController {

    private final OrderRepository repo;
    private final CustomerClient customers;
    private final InventoryClient inventory;

    public OrderController(OrderRepository repo, CustomerClient c, InventoryClient i) {
        this.repo = repo; this.customers = c; this.inventory = i;
    }

    @GetMapping
    public List<Order> all() { return repo.findAll(); }

    @GetMapping("/{id}")
    public ResponseEntity<Order> one(@PathVariable Long id) {
        return repo.findById(id).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/pending")
    public List<Order> pending() { return repo.findByStatus(OrderStatus.PENDING_RESTOCK); }

    @GetMapping("/stock-check")
    public Map<String, Object> stock(@RequestParam Long articleId, @RequestParam int quantity) {
        return inventory.check(articleId, quantity);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Order create(@RequestBody Order order) {
        try {
            customers.get(order.getCustomerId());
        } catch (FeignException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Client inconnu");
        }
        order.setId(null);
        order.setStatus(OrderStatus.CREATED);
        Order saved = repo.save(order);

        var items = saved.getLines().stream()
                .map(l -> new InventoryClient.Item(l.getArticleId(), l.getQuantity())).toList();
        String status = inventory.reserve(new InventoryClient.ReservationRequest(saved.getId(), items)).get("status");
        saved.setStatus(OrderStatus.valueOf(status));
        return repo.save(saved);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Order> update(@PathVariable Long id, @RequestBody Order o) {
        return repo.findById(id).map(existing -> {
            existing.setLines(o.getLines());
            return ResponseEntity.ok(repo.save(existing));
        }).orElse(ResponseEntity.notFound().build());
    }

    /** Appele par inventory-service quand une commande en attente est approvisionnee. */
    @PutMapping("/{id}/status")
    public ResponseEntity<Order> status(@PathVariable Long id, @RequestParam OrderStatus status) {
        return repo.findById(id).map(o -> {
            o.setStatus(status);
            return ResponseEntity.ok(repo.save(o));
        }).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (!repo.existsById(id)) return ResponseEntity.notFound().build();
        repo.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
