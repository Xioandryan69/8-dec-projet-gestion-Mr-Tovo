package entreprise.si.repository;

import entreprise.si.model.Categorie;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategorieRepository extends JpaRepository<Categorie, Integer> {

    List<Categorie> findByStatutTrue();

    List<Categorie> findByLibelleContainingIgnoreCase(String libelle);
}
