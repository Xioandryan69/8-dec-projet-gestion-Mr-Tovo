package entreprise.si.repository;

import entreprise.si.model.Inventaire;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InventaireRepository extends JpaRepository<Inventaire, Integer> {
}
