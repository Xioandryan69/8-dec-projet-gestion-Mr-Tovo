package entreprise.si.repository;

import entreprise.si.model.BonRetour;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BonRetourRepository extends JpaRepository<BonRetour, Long> {

    List<BonRetour> findByBonLivraisonId(Long bonLivraisonId);
}
