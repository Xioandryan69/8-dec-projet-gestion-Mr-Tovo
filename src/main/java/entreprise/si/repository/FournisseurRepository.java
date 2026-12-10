package entreprise.si.repository;

import entreprise.si.model.Fournisseur;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FournisseurRepository extends JpaRepository<Fournisseur, Integer> {

    Optional<Fournisseur> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Integer id);

    @Query("""
        SELECT DISTINCT f
        FROM Fournisseur f
        LEFT JOIN FETCH f.ville v
        LEFT JOIN FETCH v.province
        LEFT JOIN FETCH f.categories cf
        LEFT JOIN FETCH cf.categorie
        WHERE LOWER(f.nom) LIKE LOWER(CONCAT('%', :nom, '%'))
    """)
    List<Fournisseur> rechercherParNom(@Param("nom") String nom);

    @Query("""
        SELECT DISTINCT f
        FROM Fournisseur f
        LEFT JOIN FETCH f.ville v
        LEFT JOIN FETCH v.province
        LEFT JOIN FETCH f.categories cf
        LEFT JOIN FETCH cf.categorie
        WHERE f.statutRisque = :statutRisque
    """)
    List<Fournisseur> rechercherParStatutRisque(@Param("statutRisque") String statutRisque);

    @Query("""
        SELECT DISTINCT f
        FROM Fournisseur f
        LEFT JOIN FETCH f.categories cf
        LEFT JOIN FETCH cf.categorie
        WHERE f.id IN :ids
    """)
    List<Fournisseur> findWithCategoriesByIdIn(@Param("ids") List<Integer> ids);

    @Query("""
        SELECT DISTINCT f
        FROM Fournisseur f
        LEFT JOIN FETCH f.ville v
        LEFT JOIN FETCH v.province
        LEFT JOIN FETCH f.categories cf
        LEFT JOIN FETCH cf.categorie
        WHERE v.id = :villeId
    """)
    List<Fournisseur> findByVilleId(@Param("villeId") Integer villeId);

    @Query("""
        SELECT DISTINCT f
        FROM Fournisseur f
        JOIN f.categories cf
        LEFT JOIN FETCH f.ville v
        LEFT JOIN FETCH v.province
        LEFT JOIN FETCH f.categories cat
        LEFT JOIN FETCH cat.categorie
        WHERE cf.categorie.id = :categorieId
    """)
    List<Fournisseur> findByCategorieId(@Param("categorieId") Integer categorieId);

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
