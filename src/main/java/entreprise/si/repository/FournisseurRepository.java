package entreprise.si.repository;

import entreprise.si.model.Fournisseur;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FournisseurRepository extends JpaRepository<Fournisseur, Integer> {

    @Query("""
        SELECT DISTINCT f
        FROM Fournisseur f
        LEFT JOIN FETCH f.ville v
        LEFT JOIN FETCH v.province
        LEFT JOIN FETCH f.categories cf
        LEFT JOIN FETCH cf.categorie
    """)
    List<Fournisseur> findAllAvecCategories();

    @Query("""
        SELECT DISTINCT f
        FROM Fournisseur f
        LEFT JOIN FETCH f.ville v
        LEFT JOIN FETCH v.province
        LEFT JOIN FETCH f.categories cf
        LEFT JOIN FETCH cf.categorie
        WHERE f.id = :id
    """)
    Optional<Fournisseur> findAvecCategoriesById(@Param("id") Integer id);
}
