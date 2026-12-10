package entreprise.si.repository;

import entreprise.si.model.BonLivraison;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BonLivraisonRepository extends JpaRepository<BonLivraison, Long> {

    List<BonLivraison> findByBonCommandeId(Long bonCommandeId);
}
