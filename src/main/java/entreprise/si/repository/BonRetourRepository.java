package entreprise.si.repository;

import entreprise.si.model.BonRetour;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BonRetourRepository extends JpaRepository<BonRetour, Long> {

    @Query("""
            SELECT DISTINCT br
            FROM BonRetour br
            JOIN FETCH br.bonLivraison bl
            JOIN FETCH bl.bonCommande bc
            JOIN FETCH bc.fournisseur
            LEFT JOIN FETCH br.bonReception
            LEFT JOIN FETCH br.utilisateur
            LEFT JOIN FETCH br.details detail
            LEFT JOIN FETCH detail.produit
            ORDER BY br.dateRetour DESC, br.id DESC
            """)
    List<BonRetour> findAllComplets();

    @Query("""
            SELECT DISTINCT br
            FROM BonRetour br
            JOIN FETCH br.bonLivraison bl
            JOIN FETCH bl.bonCommande bc
            JOIN FETCH bc.fournisseur
            LEFT JOIN FETCH br.bonReception
            LEFT JOIN FETCH br.utilisateur
            LEFT JOIN FETCH br.details detail
            LEFT JOIN FETCH detail.produit
            WHERE br.id = :id
            """)
    Optional<BonRetour> findCompletById(@Param("id") Long id);

    @Query("""
            SELECT DISTINCT br
            FROM BonRetour br
            JOIN FETCH br.bonLivraison bl
            JOIN FETCH bl.bonCommande bc
            JOIN FETCH bc.fournisseur
            LEFT JOIN FETCH br.bonReception
            LEFT JOIN FETCH br.utilisateur
            LEFT JOIN FETCH br.details detail
            LEFT JOIN FETCH detail.produit
            WHERE bl.id = :bonLivraisonId
            ORDER BY br.dateRetour, br.id
            """)
    List<BonRetour> findByBonLivraisonIdComplets(@Param("bonLivraisonId") Long bonLivraisonId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT br FROM BonRetour br WHERE br.id = :id")
    Optional<BonRetour> findByIdForUpdate(@Param("id") Long id);
}
