package entreprise.si.repository;

import entreprise.si.model.DetailBonCommande;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DetailBonCommandeRepository extends JpaRepository<DetailBonCommande, Long> {

    List<DetailBonCommande> findByBonCommandeId(Long bonCommandeId);
}
