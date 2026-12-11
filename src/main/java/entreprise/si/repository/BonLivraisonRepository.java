package entreprise.si.repository;

import entreprise.si.model.BonLivraison;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BonLivraisonRepository extends JpaRepository<BonLivraison, Long> {

    List<BonLivraison> findByBonCommandeId(Long bonCommandeId);

    @Query("""
            SELECT DISTINCT bl
            FROM BonLivraison bl
            JOIN FETCH bl.bonCommande bc
            JOIN FETCH bc.demandeAchat
            JOIN FETCH bc.fournisseur
            LEFT JOIN FETCH bc.departement
            LEFT JOIN FETCH bl.utilisateur
            LEFT JOIN FETCH bl.details detail
            LEFT JOIN FETCH detail.detailBonCommande
            LEFT JOIN FETCH detail.produit
            ORDER BY bl.dateLivraison DESC, bl.id DESC
            """)
    List<BonLivraison> findAllComplets();

    @Query("""
            SELECT DISTINCT bl
            FROM BonLivraison bl
            JOIN FETCH bl.bonCommande bc
            JOIN FETCH bc.demandeAchat
            JOIN FETCH bc.fournisseur
            LEFT JOIN FETCH bc.departement
            LEFT JOIN FETCH bl.utilisateur
            LEFT JOIN FETCH bl.details detail
            LEFT JOIN FETCH detail.detailBonCommande
            LEFT JOIN FETCH detail.produit
            WHERE bl.bonCommande.id = :bonCommandeId
            ORDER BY bl.dateLivraison, bl.id
            """)
    List<BonLivraison> findByBonCommandeIdComplets(@Param("bonCommandeId") Long bonCommandeId);

    @Query("""
            SELECT DISTINCT bl
            FROM BonLivraison bl
            JOIN FETCH bl.bonCommande bc
            JOIN FETCH bc.demandeAchat
            JOIN FETCH bc.fournisseur
            LEFT JOIN FETCH bc.departement
            LEFT JOIN FETCH bl.utilisateur
            LEFT JOIN FETCH bl.details detail
            LEFT JOIN FETCH detail.detailBonCommande
            LEFT JOIN FETCH detail.produit
            WHERE bl.id = :id
            """)
    Optional<BonLivraison> findCompletById(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT bl FROM BonLivraison bl WHERE bl.id = :id")
    Optional<BonLivraison> findByIdForUpdate(@Param("id") Long id);
}
