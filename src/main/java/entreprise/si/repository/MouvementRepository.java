package entreprise.si.repository;

import entreprise.si.model.Mouvement;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface MouvementRepository extends JpaRepository<Mouvement, Integer> {

    boolean existsByReferenceStartingWith(String prefix);

    @Query("""
            SELECT DISTINCT m
            FROM Mouvement m
            LEFT JOIN FETCH m.departement
            LEFT JOIN FETCH m.departementDestination
            LEFT JOIN FETCH m.utilisateur
            LEFT JOIN FETCH m.details
            """)
    List<Mouvement> findAllWithRelations();

    @Query("""
            SELECT m
            FROM Mouvement m
            LEFT JOIN FETCH m.departement
            LEFT JOIN FETCH m.departementDestination
            LEFT JOIN FETCH m.utilisateur
            WHERE m.id = :id
            """)
    Optional<Mouvement> findByIdWithRelations(Integer id);

    @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT m FROM Mouvement m WHERE m.id = :id")
    Optional<Mouvement> findByIdForUpdate(Integer id);
}
