package entreprise.si.repository;

import entreprise.si.model.Ville;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VilleRepository extends JpaRepository<Ville, Integer> {
    List<Ville> findByLibelleContainingIgnoreCase(String libelle);
    List<Ville> findByProvinceId(Integer provinceId);
    boolean existsByLibelleIgnoreCaseAndProvinceId(String libelle, Integer provinceId);

    @Query("""
        SELECT v
        FROM Ville v
        JOIN FETCH v.province
        WHERE v.id = :id
    """)
    java.util.Optional<Ville> findAvecProvinceById(@Param("id") Integer id);
}