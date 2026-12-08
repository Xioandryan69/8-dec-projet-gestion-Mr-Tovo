package entreprise.si.repository;

import entreprise.si.model.DetailMouvement;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DetailMouvementRepository extends JpaRepository<DetailMouvement, Integer> {
}
