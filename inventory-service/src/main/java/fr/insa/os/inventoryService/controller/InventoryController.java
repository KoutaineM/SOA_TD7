package fr.insa.os.inventoryService.controller;

import fr.insa.os.inventoryService.model.*;
import fr.insa.os.inventoryService.repository.*;
import fr.insa.os.inventoryService.service.InventoryService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/inventory")
public class InventoryController {

    private final ArticleRepository articles;
    private final BackOrderRepository backOrders;
    private final InventoryService service;

    public InventoryController(ArticleRepository a, BackOrderRepository b, InventoryService s) {
        this.articles = a; this.backOrders = b; this.service = s;
    }

    // ---- Gestion du stock
    @GetMapping("/articles")
    public List<Article> all() { return articles.findAll(); }

    @GetMapping("/articles/{id}")
    public ResponseEntity<Article> one(@PathVariable Long id) {
        return articles.findById(id).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/articles")
    @ResponseStatus(HttpStatus.CREATED)
    public Article create(@Valid @RequestBody Article a) {
        a.setId(null);
        Article saved = articles.save(a);
        service.processBackOrders();
        return saved;
    }

    @PutMapping("/articles/{id}")
    public ResponseEntity<Article> update(@PathVariable Long id, @Valid @RequestBody Article a) {
        if (!articles.existsById(id)) return ResponseEntity.notFound().build();
        a.setId(id);
        Article saved = articles.save(a);
        service.processBackOrders();   // un reapprovisionnement peut debloquer des commandes
        return ResponseEntity.ok(saved);
    }

    @DeleteMapping("/articles/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (!articles.existsById(id)) return ResponseEntity.notFound().build();
        articles.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    // ---- Verification du stock
    @GetMapping("/articles/{id}/check")
    public ResponseEntity<Map<String, Object>> check(@PathVariable Long id, @RequestParam int quantity) {
        return articles.findById(id)
                .map(a -> ResponseEntity.ok(Map.<String, Object>of(
                        "articleId", id, "requested", quantity,
                        "available", a.getQuantity(), "inStock", a.getQuantity() >= quantity)))
                .orElse(ResponseEntity.notFound().build());
    }

    // ---- Appele par order-service
    @PostMapping("/reserve")
    public Map<String, String> reserve(@RequestBody ReservationRequest req) {
        return Map.of("status", service.reserve(req));
    }

    // ---- Commandes en attente d'approvisionnement
    @GetMapping("/backorders")
    public List<BackOrder> pending() { return backOrders.findByFulfilledFalseOrderByIdAsc(); }

    @PostMapping("/backorders/process")
    public Map<String, Integer> process() { return Map.of("fulfilled", service.processBackOrders()); }
}
