package entreprise.si.repository;

import entreprise.si.model.DemandeAchat;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DemandeAchatRepository extends JpaRepository<DemandeAchat, Integer> {

    long countByStatut(String statut);

    @Query("""
        SELECT d FROM DemandeAchat d
        LEFT JOIN FETCH d.lignes l
        LEFT JOIN FETCH l.produit
        WHERE d.statut = 'BROUILLON'
          AND d.departement.id = :departementId
          AND l.produit.id = :produitId
    """)
    List<DemandeAchat> findBrouillonByDepartementAndProduit(
            @Param("departementId") Integer departementId,
            @Param("produitId") Integer produitId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT d FROM DemandeAchat d WHERE d.id = :id")
    Optional<DemandeAchat> findByIdForUpdate(@Param("id") Integer id);

    @Query("""
        SELECT DISTINCT d
        FROM DemandeAchat d
        LEFT JOIN FETCH d.departement
        LEFT JOIN FETCH d.utilisateur
        LEFT JOIN FETCH d.lignes l
        LEFT JOIN FETCH l.produit
        WHERE d.statut = :statut
        ORDER BY d.dateDemande
    """)
    List<DemandeAchat> findAllByStatutAvecLignes(@Param("statut") String statut);

    @Query("""
        SELECT DISTINCT d
        FROM DemandeAchat d
        LEFT JOIN FETCH d.departement
        LEFT JOIN FETCH d.utilisateur
        LEFT JOIN FETCH d.lignes l
        LEFT JOIN FETCH l.produit
        ORDER BY d.dateDemande DESC
    """)
    List<DemandeAchat> findAllAvecLignes();

    @Query("""
        SELECT d
        FROM DemandeAchat d
        LEFT JOIN FETCH d.departement
        LEFT JOIN FETCH d.utilisateur
        LEFT JOIN FETCH d.lignes l
        LEFT JOIN FETCH l.produit p
        LEFT JOIN FETCH p.categorie
        WHERE d.id = :id
    """)
    Optional<DemandeAchat> findAvecLignesById(@Param("id") Integer id);

    @Query("""
        SELECT DISTINCT d
        FROM DemandeAchat d
        LEFT JOIN FETCH d.departement dep
        LEFT JOIN FETCH dep.ville v
        LEFT JOIN FETCH v.province
        LEFT JOIN FETCH d.lignes l
        LEFT JOIN FETCH l.produit p
        LEFT JOIN FETCH p.categorie
        WHERE d.id = :id
    """)
    Optional<DemandeAchat> findContexteEvaluationById(@Param("id") Integer id);
}
