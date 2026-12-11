package entreprise.si.repository;

import entreprise.si.model.Facture;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FactureRepository extends JpaRepository<Facture, Long> {

    boolean existsByReference(String reference);

    @Query("""
        SELECT DISTINCT f
        FROM Facture f
        JOIN FETCH f.bonCommande
        JOIN FETCH f.bonLivraison
        JOIN FETCH f.fournisseur
        LEFT JOIN FETCH f.bonReception
        LEFT JOIN FETCH f.utilisateur
        LEFT JOIN FETCH f.details d
        LEFT JOIN FETCH d.produit
        WHERE f.bonReception.id = :bonReceptionId
    """)
    Optional<Facture> findCompletByBonReceptionId(@Param("bonReceptionId") Long bonReceptionId);

    @Query("""
        SELECT DISTINCT f
        FROM Facture f
        JOIN FETCH f.bonCommande
        JOIN FETCH f.bonLivraison
        JOIN FETCH f.fournisseur
        LEFT JOIN FETCH f.bonReception
        LEFT JOIN FETCH f.utilisateur
        LEFT JOIN FETCH f.details d
        LEFT JOIN FETCH d.produit
        WHERE f.bonLivraison.id = :bonLivraisonId
        ORDER BY f.dateFacture, f.id
    """)
    List<Facture> findByBonLivraisonIdComplets(@Param("bonLivraisonId") Long bonLivraisonId);

    @Query("""
        SELECT DISTINCT f
        FROM Facture f
        JOIN FETCH f.bonCommande
        JOIN FETCH f.bonLivraison
        JOIN FETCH f.fournisseur
        LEFT JOIN FETCH f.bonReception
        LEFT JOIN FETCH f.utilisateur
        LEFT JOIN FETCH f.details d
        LEFT JOIN FETCH d.produit
        ORDER BY f.dateFacture DESC, f.id DESC
    """)
    List<Facture> findAllComplet();

    @Query("""
        SELECT DISTINCT f
        FROM Facture f
        JOIN FETCH f.bonCommande
        JOIN FETCH f.bonLivraison
        JOIN FETCH f.fournisseur
        LEFT JOIN FETCH f.bonReception
        LEFT JOIN FETCH f.utilisateur
        LEFT JOIN FETCH f.details d
        LEFT JOIN FETCH d.produit
        WHERE f.id = :id
    """)
    Optional<Facture> findCompletById(@Param("id") Long id);
}
