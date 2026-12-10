package entreprise.si.repository;

import entreprise.si.model.Departement;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface DepartementRepository extends JpaRepository<Departement, Integer> {

    @Query("""
        SELECT d
        FROM Departement d
        LEFT JOIN FETCH d.ville
        LEFT JOIN FETCH d.manager
        ORDER BY d.libelle
    """)
    List<Departement> findAllAvecRelations();

    boolean existsByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCaseAndIdNot(String code, Integer id);
}
