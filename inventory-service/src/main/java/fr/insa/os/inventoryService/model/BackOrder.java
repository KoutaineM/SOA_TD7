package fr.insa.os.inventoryService.model;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;
import lombok.Data;

/** Commande en attente d'approvisionnement (une ligne par commande). */
@Data
@Entity
public class BackOrder {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long orderId;
    private boolean fulfilled;
    @ElementCollection(fetch = FetchType.EAGER)
    private List<Line> lines = new ArrayList<>();
    
    

    public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public Long getOrderId() {
		return orderId;
	}

	public void setOrderId(Long orderId) {
		this.orderId = orderId;
	}

	public boolean isFulfilled() {
		return fulfilled;
	}

	public void setFulfilled(boolean fulfilled) {
		this.fulfilled = fulfilled;
	}

	public List<Line> getLines() {
		return lines;
	}

	public void setLines(List<Line> lines) {
		this.lines = lines;
	}

	@Embeddable
    @Data
    public static class Line {
        private Long articleId;
        private int quantity;
        
		public Long getArticleId() {
			return articleId;
		}
		public void setArticleId(Long articleId) {
			this.articleId = articleId;
		}
		public int getQuantity() {
			return quantity;
		}
		public void setQuantity(int quantity) {
			this.quantity = quantity;
		}
        
        
    }
}
