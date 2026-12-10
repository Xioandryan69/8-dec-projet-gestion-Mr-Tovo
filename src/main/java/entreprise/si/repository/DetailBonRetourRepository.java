package entreprise.si.repository;

import entreprise.si.model.DetailBonRetour;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DetailBonRetourRepository extends JpaRepository<DetailBonRetour, Long> {

    List<DetailBonRetour> findByBonRetourId(Long bonRetourId);
}
