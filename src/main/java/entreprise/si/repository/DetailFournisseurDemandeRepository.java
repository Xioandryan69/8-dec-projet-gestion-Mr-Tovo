package entreprise.si.repository;

import entreprise.si.model.DetailFournisseurDemande;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DetailFournisseurDemandeRepository
        extends JpaRepository<DetailFournisseurDemande, Integer> {
}
