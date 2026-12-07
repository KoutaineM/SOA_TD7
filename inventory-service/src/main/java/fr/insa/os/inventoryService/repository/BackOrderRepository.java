package fr.insa.os.inventoryService.repository;

import fr.insa.os.inventoryService.model.BackOrder;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BackOrderRepository extends JpaRepository<BackOrder, Long> {
    List<BackOrder> findByFulfilledFalseOrderByIdAsc();
}
