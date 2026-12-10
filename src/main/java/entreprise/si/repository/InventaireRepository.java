package entreprise.si.repository;

import entreprise.si.model.Inventaire;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface InventaireRepository extends JpaRepository<Inventaire, Integer> {

    @Query("""
            SELECT i
            FROM Inventaire i
            JOIN FETCH i.departement
            LEFT JOIN FETCH i.utilisateur
            ORDER BY i.dateInventaire DESC
            """)
    List<Inventaire> findAllAvecRelations();
}
