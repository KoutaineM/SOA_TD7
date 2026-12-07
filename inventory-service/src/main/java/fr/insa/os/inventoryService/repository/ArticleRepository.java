package fr.insa.os.inventoryService.repository;

import fr.insa.os.inventoryService.model.Article;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ArticleRepository extends JpaRepository<Article, Long> {}
