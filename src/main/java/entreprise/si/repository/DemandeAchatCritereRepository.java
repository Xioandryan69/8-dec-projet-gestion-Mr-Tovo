package entreprise.si.repository;

import entreprise.si.model.DemandeAchatCritere;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface DemandeAchatCritereRepository extends JpaRepository<DemandeAchatCritere, Integer> {

    @Query("""
        SELECT dc
        FROM DemandeAchatCritere dc
        JOIN FETCH dc.critere
        WHERE dc.ligneDemande.id = :ligneId
    """)
    List<DemandeAchatCritere> findByLigneId(@Param("ligneId") Integer ligneId);

    @Query("""
        SELECT dc
        FROM DemandeAchatCritere dc
        JOIN FETCH dc.ligneDemande ld
        JOIN FETCH ld.demandeAchat
        WHERE dc.id = :id
    """)
    Optional<DemandeAchatCritere> findWithDemandeById(@Param("id") Integer id);
}
