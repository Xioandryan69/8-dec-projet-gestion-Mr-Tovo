package entreprise.si.repository;

import entreprise.si.model.CategorieFournisseur;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategorieFournisseurRepository
        extends JpaRepository<CategorieFournisseur, Integer> {
}
