package entreprise.si.repository;

import entreprise.si.model.DetailBonReception;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DetailBonReceptionRepository extends JpaRepository<DetailBonReception, Long> {

    List<DetailBonReception> findByBonReceptionId(Long bonReceptionId);
}
