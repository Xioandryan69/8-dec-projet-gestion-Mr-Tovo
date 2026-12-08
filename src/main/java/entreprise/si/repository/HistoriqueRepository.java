package entreprise.si.repository;

import entreprise.si.model.Historique;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HistoriqueRepository extends JpaRepository<Historique, Integer> {
}
