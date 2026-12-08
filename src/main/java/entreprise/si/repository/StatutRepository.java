package entreprise.si.repository;

import entreprise.si.model.Statut;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StatutRepository extends JpaRepository<Statut, Integer> {

    Optional<Statut> findByCode(String code);

    List<Statut> findByDomaine(String domaine);
}