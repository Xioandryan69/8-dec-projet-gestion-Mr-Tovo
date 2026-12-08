package entreprise.si.repository;

import entreprise.si.model.DetailInventaire;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DetailInventaireRepository extends JpaRepository<DetailInventaire, Integer> {
}
