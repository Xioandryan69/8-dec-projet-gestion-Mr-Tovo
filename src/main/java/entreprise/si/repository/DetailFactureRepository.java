package entreprise.si.repository;

import entreprise.si.model.DetailFacture;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DetailFactureRepository extends JpaRepository<DetailFacture, Long> {
}
