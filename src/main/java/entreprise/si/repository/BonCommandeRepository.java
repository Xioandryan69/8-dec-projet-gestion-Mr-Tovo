package entreprise.si.repository;

import entreprise.si.model.BonCommande;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BonCommandeRepository extends JpaRepository<BonCommande, Long> {

    List<BonCommande> findByDemandeAchatId(Integer demandeAchatId);

    List<BonCommande> findByFournisseurId(Integer fournisseurId);
}
