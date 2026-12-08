package entreprise.si.repository;

import entreprise.si.model.Ville;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VilleRepository extends JpaRepository<Ville, Integer> {
    List<Ville> findByLibelleContainingIgnoreCase(String libelle);
    List<Ville> findByProvinceId(Integer provinceId);
    boolean existsByLibelleIgnoreCaseAndProvinceId(String libelle, Integer provinceId);
}