package entreprise.si.repository;

import entreprise.si.model.BonCommande;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BonCommandeRepository extends JpaRepository<BonCommande, Long> {

    List<BonCommande> findByDemandeAchatId(Integer demandeAchatId);

    List<BonCommande> findByFournisseurId(Integer fournisseurId);

    Optional<BonCommande> findByFournisseurReponseId(Long reponseId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT bc FROM BonCommande bc WHERE bc.id = :id")
    Optional<BonCommande> findByIdForUpdate(@Param("id") Long id);

    @Query("""
        SELECT DISTINCT bc
        FROM BonCommande bc
        JOIN FETCH bc.demandeAchat
        JOIN FETCH bc.fournisseur
        LEFT JOIN FETCH bc.departement
        LEFT JOIN FETCH bc.utilisateur
        LEFT JOIN FETCH bc.details detail
        LEFT JOIN FETCH detail.produit
        WHERE (:statut IS NULL OR bc.statut = :statut)
          AND (:fournisseurId IS NULL OR bc.fournisseur.id = :fournisseurId)
        ORDER BY bc.dateCommande DESC, bc.id DESC
    """)
    List<BonCommande> findAllCompletFiltre(
            @Param("statut") String statut,
            @Param("fournisseurId") Integer fournisseurId);

    @Query("""
        SELECT DISTINCT bc
        FROM BonCommande bc
        JOIN FETCH bc.demandeAchat
        JOIN FETCH bc.fournisseur
        LEFT JOIN FETCH bc.departement
        LEFT JOIN FETCH bc.utilisateur
        LEFT JOIN FETCH bc.details detail
        LEFT JOIN FETCH detail.produit
        WHERE bc.id = :id
    """)
    Optional<BonCommande> findCompletById(@Param("id") Long id);
}
