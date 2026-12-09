package entreprise.si.repository;

import entreprise.si.model.DemandeAchat;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DemandeAchatRepository extends JpaRepository<DemandeAchat, Integer> {

    @Query("""
        SELECT DISTINCT d
        FROM DemandeAchat d
        LEFT JOIN FETCH d.departement
        LEFT JOIN FETCH d.utilisateur
        LEFT JOIN FETCH d.lignes l
        LEFT JOIN FETCH l.produit
        LEFT JOIN FETCH l.criteres dc
        LEFT JOIN FETCH dc.critere
        ORDER BY d.dateDemande DESC
    """)
    List<DemandeAchat> findAllAvecLignes();

    @Query("""
        SELECT d
        FROM DemandeAchat d
        LEFT JOIN FETCH d.departement
        LEFT JOIN FETCH d.utilisateur
        LEFT JOIN FETCH d.lignes l
        LEFT JOIN FETCH l.produit
        LEFT JOIN FETCH l.criteres dc
        LEFT JOIN FETCH dc.critere
        WHERE d.id = :id
    """)
    Optional<DemandeAchat> findAvecLignesById(@Param("id") Integer id);
}
