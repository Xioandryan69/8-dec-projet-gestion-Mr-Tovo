package entreprise.si.repository;

import entreprise.si.model.Stock;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface StockRepository extends JpaRepository<Stock, Integer> {
    List<Stock> findByDepartementId(Integer departementId);

    Optional<Stock> findByProduitIdAndDepartementId(Integer produitId, Integer departementId);

    @Query("""
        SELECT s
        FROM Stock s
        JOIN FETCH s.produit p
        LEFT JOIN FETCH p.categorie
        JOIN FETCH s.departement
        ORDER BY s.departement.libelle, p.libelle
    """)
    List<Stock> findAllAvecRelations();

    @Query("""
        SELECT s
        FROM Stock s
        JOIN FETCH s.produit
        JOIN FETCH s.departement
        WHERE s.quantite <= s.stockMinimum
        ORDER BY s.departement.libelle, s.produit.libelle
    """)
    List<Stock> findStocksEnAlerte();

    @Query("""
        SELECT COUNT(s)
        FROM Stock s
        WHERE s.quantite <= s.stockMinimum
    """)
    long countStocksEnAlerte();
}
