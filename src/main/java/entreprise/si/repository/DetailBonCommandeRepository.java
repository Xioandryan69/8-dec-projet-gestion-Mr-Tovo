package entreprise.si.repository;

import entreprise.si.model.DetailBonCommande;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.repository.query.Param;

public interface DetailBonCommandeRepository extends JpaRepository<DetailBonCommande, Long> {

    @Query("""
        SELECT detail
        FROM DetailBonCommande detail
        JOIN FETCH detail.bonCommande bonCommande
        JOIN FETCH detail.produit
        LEFT JOIN FETCH bonCommande.demandeAchat
        LEFT JOIN FETCH bonCommande.fournisseur
        LEFT JOIN FETCH bonCommande.departement
        LEFT JOIN FETCH bonCommande.utilisateur
        WHERE bonCommande.id = :bonCommandeId
    """)
    List<DetailBonCommande> findByBonCommandeId(@Param("bonCommandeId") Long bonCommandeId);
}
