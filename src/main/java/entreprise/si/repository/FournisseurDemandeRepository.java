package entreprise.si.repository;

import entreprise.si.model.FournisseurDemande;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

public interface FournisseurDemandeRepository extends JpaRepository<FournisseurDemande, Integer> {

    boolean existsByFournisseur_Id(Integer fournisseurId);

    Optional<FournisseurDemande> findByDemandeAchatIdAndFournisseurId(
            Integer demandeAchatId, Integer fournisseurId);

    @Modifying
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @Query("""
        UPDATE FournisseurDemande fd
        SET fd.statut = :statut, fd.dateEnvoi = :dateEnvoi
        WHERE fd.id = :id AND fd.statut = 'EN_COURS'
    """)
    int finaliserEnvoi(@Param("id") Integer id,
                       @Param("statut") String statut,
                       @Param("dateEnvoi") LocalDateTime dateEnvoi);

    @Modifying
    @Query("""
        UPDATE FournisseurDemande fd
        SET fd.statut = 'EN_COURS', fd.dateEnvoi = null
        WHERE fd.id = :id AND fd.statut = 'ECHEC'
    """)
    int marquerEnCoursSiEchec(@Param("id") Integer id);

    @Query("""
        SELECT DISTINCT fd
        FROM FournisseurDemande fd
        JOIN FETCH fd.demandeAchat d
        JOIN FETCH fd.fournisseur f
        LEFT JOIN FETCH fd.lignes dl
        LEFT JOIN FETCH dl.ligneDemande ld
        LEFT JOIN FETCH ld.produit
        WHERE d.id = :demandeId
    """)
    List<FournisseurDemande> findByDemandeId(@Param("demandeId") Integer demandeId);

    @Query("""
        SELECT fd
        FROM FournisseurDemande fd
        JOIN FETCH fd.fournisseur f
        LEFT JOIN FETCH f.ville v
        LEFT JOIN FETCH v.province
        LEFT JOIN FETCH fd.lignes dl
        LEFT JOIN FETCH dl.ligneDemande
        WHERE fd.demandeAchat.id = :demandeId
        ORDER BY fd.id
    """)
    List<FournisseurDemande> findSolicitationsByDemandeId(@Param("demandeId") Integer demandeId);

    @Query("""
        SELECT fd
        FROM FournisseurDemande fd
        JOIN FETCH fd.demandeAchat d
        JOIN FETCH fd.fournisseur f
        LEFT JOIN FETCH fd.lignes dl
        LEFT JOIN FETCH dl.ligneDemande ld
        LEFT JOIN FETCH ld.produit
        WHERE fd.id = :id
    """)
    Optional<FournisseurDemande> findCompletById(@Param("id") Integer id);
}
