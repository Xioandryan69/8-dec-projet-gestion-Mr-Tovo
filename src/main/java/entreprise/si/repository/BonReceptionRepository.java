package entreprise.si.repository;

import entreprise.si.model.BonReception;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BonReceptionRepository extends JpaRepository<BonReception, Long> {

    List<BonReception> findByBonLivraisonId(Long bonLivraisonId);

    @Query("""
            SELECT DISTINCT br
            FROM BonReception br
            JOIN FETCH br.bonLivraison bl
            JOIN FETCH bl.bonCommande bc
            JOIN FETCH bc.fournisseur
            LEFT JOIN FETCH bc.departement
            LEFT JOIN FETCH br.fournisseur
            LEFT JOIN FETCH br.utilisateur
            LEFT JOIN FETCH br.details detail
            LEFT JOIN FETCH detail.produit
            ORDER BY br.dateArrive DESC, br.id DESC
            """)
    List<BonReception> findAllComplets();

    @Query("""
            SELECT DISTINCT br
            FROM BonReception br
            JOIN FETCH br.bonLivraison bl
            JOIN FETCH bl.bonCommande bc
            JOIN FETCH bc.fournisseur
            LEFT JOIN FETCH bc.departement
            LEFT JOIN FETCH br.fournisseur
            LEFT JOIN FETCH br.utilisateur
            LEFT JOIN FETCH br.details detail
            LEFT JOIN FETCH detail.produit
            WHERE br.id = :id
            """)
    Optional<BonReception> findCompletById(@Param("id") Long id);

    Optional<BonReception> findFirstByBonLivraisonIdAndStatutIn(
            Long bonLivraisonId, List<String> statuts);

    List<BonReception> findByBonLivraisonIdAndStatutIn(Long bonLivraisonId, List<String> statuts);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT br FROM BonReception br WHERE br.id = :id")
    Optional<BonReception> findByIdForUpdate(@Param("id") Long id);

    boolean existsByBonLivraisonIdAndStatutIn(Long bonLivraisonId, List<String> statuts);
}
