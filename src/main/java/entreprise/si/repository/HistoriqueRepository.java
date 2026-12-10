package entreprise.si.repository;

import entreprise.si.model.Historique;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface HistoriqueRepository extends JpaRepository<Historique, Integer> {

    @Query("""
            SELECT COALESCE(SUM(h.quantite), 0)
            FROM Historique h
            WHERE h.typeMouvement = 'ENTREE'
              AND h.produit.id = :produitId
              AND h.motif LIKE CONCAT(:motifPrefix, '%')
            """)
    Long sumQuantitesLivrees(@Param("produitId") Integer produitId,
                             @Param("motifPrefix") String motifPrefix);
}
