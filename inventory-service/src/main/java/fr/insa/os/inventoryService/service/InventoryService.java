package fr.insa.os.inventoryService.service;

import fr.insa.os.inventoryService.client.OrderClient;
import fr.insa.os.inventoryService.model.*;
import fr.insa.os.inventoryService.repository.*;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InventoryService {

    private static final Logger log = LoggerFactory.getLogger(InventoryService.class);
    private final ArticleRepository articles;
    private final BackOrderRepository backOrders;
    private final OrderClient orderClient;

    public InventoryService(ArticleRepository a, BackOrderRepository b, OrderClient o) {
        this.articles = a; this.backOrders = b; this.orderClient = o;
    }

    private boolean available(Long articleId, int qty) {
        return articles.findById(articleId).map(a -> a.getQuantity() >= qty).orElse(false);
    }

    private void decrement(List<ReservationRequest.Item> items) {
        for (var i : items) {
            Article a = articles.findById(i.articleId()).orElseThrow();
            a.setQuantity(a.getQuantity() - i.quantity());
            articles.save(a);
        }
    }

    /** @return "RESERVED" ou "PENDING_RESTOCK" */
    @Transactional
    public String reserve(ReservationRequest req) {
        boolean ok = req.lines().stream().allMatch(l -> available(l.articleId(), l.quantity()));
        if (ok) {
            decrement(req.lines());
            return "RESERVED";
        }
        BackOrder bo = new BackOrder();
        bo.setOrderId(req.orderId());
        for (var l : req.lines()) {
            BackOrder.Line line = new BackOrder.Line();
            line.setArticleId(l.articleId());
            line.setQuantity(l.quantity());
            bo.getLines().add(line);
        }
        backOrders.save(bo);
        return "PENDING_RESTOCK";
    }

    /** Traite les commandes en attente (FIFO) apres un reapprovisionnement. */
    @Transactional
    public int processBackOrders() {
        int done = 0;
        for (BackOrder bo : backOrders.findByFulfilledFalseOrderByIdAsc()) {
            var items = bo.getLines().stream()
                    .map(l -> new ReservationRequest.Item(l.getArticleId(), l.getQuantity())).toList();
            if (items.stream().allMatch(i -> available(i.articleId(), i.quantity()))) {
                decrement(items);
                bo.setFulfilled(true);
                backOrders.save(bo);
                try {
                    orderClient.updateStatus(bo.getOrderId(), "RESERVED");
                } catch (Exception e) {
                    log.warn("order-service injoignable pour la commande {}: {}", bo.getOrderId(), e.getMessage());
                }
                done++;
            }
        }
        return done;
    }
}
