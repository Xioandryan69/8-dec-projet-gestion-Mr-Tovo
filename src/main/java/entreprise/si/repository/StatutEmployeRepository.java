package entreprise.si.repository;

import entreprise.si.model.StatutEmploye;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StatutEmployeRepository extends JpaRepository<StatutEmploye, Integer> {
}
