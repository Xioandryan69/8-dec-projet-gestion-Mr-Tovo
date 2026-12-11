package entreprise.si.repository;

import entreprise.si.model.FournisseurComparaisonIA;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FournisseurComparaisonIARepository extends JpaRepository<FournisseurComparaisonIA, Long> {

    Optional<FournisseurComparaisonIA> findTopByDemandeAchatIdOrderByDateAnalyseDesc(Integer demandeAchatId);

    Optional<FournisseurComparaisonIA> findByIdAndDemandeAchatId(Long id, Integer demandeAchatId);
}
