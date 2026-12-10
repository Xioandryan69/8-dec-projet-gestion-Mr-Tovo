package entreprise.si.repository;

import entreprise.si.model.CategorieFournisseur;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategorieFournisseurRepository
        extends JpaRepository<CategorieFournisseur, Integer> {

    boolean existsByFournisseurIdAndCategorieId(Integer fournisseurId, Integer categorieId);

    Optional<CategorieFournisseur> findByFournisseurIdAndCategorieId(
            Integer fournisseurId, Integer categorieId);
}
