package entreprise.si.repository;

import entreprise.si.model.Stock;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StockRepository extends JpaRepository<Stock, Integer> {
    List<Stock> findByDepartementId(Integer departementId);
}
