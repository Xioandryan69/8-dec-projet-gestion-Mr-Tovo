package entreprise.si.repository;

import entreprise.si.model.Inventaire;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Lock;

public interface InventaireRepository extends JpaRepository<Inventaire, Integer> {

    @Query("""
            SELECT i
            FROM Inventaire i
            JOIN FETCH i.departement
            LEFT JOIN FETCH i.utilisateur
            ORDER BY i.dateInventaire DESC
            """)
    List<Inventaire> findAllAvecRelations();

    @Query("""
            SELECT i
            FROM Inventaire i
            JOIN FETCH i.departement
            LEFT JOIN FETCH i.utilisateur
            WHERE i.id = :id
            """)
    Optional<Inventaire> findAvecRelationsById(@Param("id") Integer id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT i
            FROM Inventaire i
            JOIN FETCH i.departement
            LEFT JOIN FETCH i.utilisateur
            WHERE i.id = :id
            """)
    Optional<Inventaire> findAvecRelationsByIdForUpdate(@Param("id") Integer id);
}
