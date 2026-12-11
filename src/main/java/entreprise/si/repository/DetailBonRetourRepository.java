package entreprise.si.repository;

import entreprise.si.model.DetailBonRetour;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DetailBonRetourRepository extends JpaRepository<DetailBonRetour, Long> {

    @Query("""
            SELECT detail
            FROM DetailBonRetour detail
            JOIN FETCH detail.produit
            JOIN FETCH detail.bonRetour retour
            JOIN FETCH retour.bonLivraison livraison
            JOIN FETCH livraison.bonCommande commande
            JOIN FETCH commande.fournisseur
            LEFT JOIN FETCH retour.bonReception
            LEFT JOIN FETCH retour.utilisateur
            WHERE retour.id = :bonRetourId
            ORDER BY detail.id
            """)
    List<DetailBonRetour> findByBonRetourIdComplets(@Param("bonRetourId") Long bonRetourId);

    @Query("""
            SELECT detail
            FROM DetailBonRetour detail
            JOIN FETCH detail.produit
            JOIN FETCH detail.bonRetour retour
            JOIN FETCH retour.bonLivraison livraison
            JOIN FETCH livraison.bonCommande commande
            JOIN FETCH commande.fournisseur
            LEFT JOIN FETCH retour.bonReception
            LEFT JOIN FETCH retour.utilisateur
            WHERE detail.id = :id
            """)
    Optional<DetailBonRetour> findCompletById(@Param("id") Long id);
}
