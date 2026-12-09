package entreprise.si.repository;

import entreprise.si.model.Critere;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CritereRepository extends JpaRepository<Critere, Integer> {
    Optional<Critere> findByLibelleIgnoreCase(String libelle);
}
