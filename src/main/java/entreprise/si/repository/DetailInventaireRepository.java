package entreprise.si.repository;

import entreprise.si.model.DetailInventaire;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DetailInventaireRepository extends JpaRepository<DetailInventaire, Integer> {
    List<DetailInventaire> findByInventaireId(Integer inventaireId);

    @Query("""
            SELECT d
            FROM DetailInventaire d
            JOIN FETCH d.produit
            WHERE d.inventaire.id = :inventaireId
            ORDER BY d.id
            """)
    List<DetailInventaire> findByInventaireIdAvecProduits(@Param("inventaireId") Integer inventaireId);
}
