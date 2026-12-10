package entreprise.si.repository;

import entreprise.si.model.Employe;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface EmployeRepository extends JpaRepository<Employe, Integer> {

    @Query("""
        SELECT e
        FROM Employe e
        LEFT JOIN FETCH e.utilisateur
        ORDER BY e.nom, e.prenom
    """)
    List<Employe> findAllAvecUtilisateur();

    @Query("""
        SELECT e
        FROM Employe e
        LEFT JOIN FETCH e.utilisateur
        WHERE e.id = :id
    """)
    Optional<Employe> findAvecUtilisateurById(Integer id);

    boolean existsByMatriculeIgnoreCase(String matricule);

    boolean existsByMatriculeIgnoreCaseAndIdNot(String matricule, Integer id);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Integer id);

    boolean existsByUtilisateurIdAndIdNot(Integer utilisateurId, Integer id);

    boolean existsByUtilisateurId(Integer utilisateurId);
}
