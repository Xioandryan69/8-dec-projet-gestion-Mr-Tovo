package entreprise.si.repository;

import entreprise.si.model.BonReception;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BonReceptionRepository extends JpaRepository<BonReception, Long> {

    List<BonReception> findByBonLivraisonId(Long bonLivraisonId);
}
