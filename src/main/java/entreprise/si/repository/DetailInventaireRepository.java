package entreprise.si.repository;

import entreprise.si.model.DetailInventaire;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DetailInventaireRepository extends JpaRepository<DetailInventaire, Integer> {
    List<DetailInventaire> findByInventaireId(Integer inventaireId);
}
