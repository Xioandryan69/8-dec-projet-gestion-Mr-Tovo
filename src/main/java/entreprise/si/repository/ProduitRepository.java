
package entreprise.si.repository;

import entreprise.si.model.Produit;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ProduitRepository extends JpaRepository<Produit, Integer> {


    @Query("""
        SELECT p
        FROM Produit p
        LEFT JOIN FETCH p.categorie
    """)
    List<Produit> findAllWithCategorie();

    @Query("""
        SELECT p
        FROM Produit p
        LEFT JOIN FETCH p.categorie
        WHERE p.id = :id
    """)
    Optional<Produit> findByIdWithCategorie(@Param("id") Integer id);
}
