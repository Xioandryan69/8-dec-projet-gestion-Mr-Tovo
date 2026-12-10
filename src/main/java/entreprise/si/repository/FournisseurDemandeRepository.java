package entreprise.si.repository;

import entreprise.si.model.FournisseurDemande;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FournisseurDemandeRepository extends JpaRepository<FournisseurDemande, Integer> {

    boolean existsByFournisseur_Id(Integer fournisseurId);

    @Query("""
        SELECT DISTINCT fd
        FROM FournisseurDemande fd
        JOIN FETCH fd.demandeAchat d
        JOIN FETCH fd.fournisseur f
        LEFT JOIN FETCH fd.lignes dl
        LEFT JOIN FETCH dl.ligneDemande ld
        LEFT JOIN FETCH ld.produit
        WHERE d.id = :demandeId
    """)
    List<FournisseurDemande> findByDemandeId(@Param("demandeId") Integer demandeId);

    @Query("""
        SELECT fd
        FROM FournisseurDemande fd
        JOIN FETCH fd.fournisseur f
        LEFT JOIN FETCH f.ville v
        LEFT JOIN FETCH v.province
        LEFT JOIN FETCH fd.lignes dl
        LEFT JOIN FETCH dl.ligneDemande
        WHERE fd.demandeAchat.id = :demandeId
        ORDER BY fd.id
    """)
    List<FournisseurDemande> findSolicitationsByDemandeId(@Param("demandeId") Integer demandeId);

    @Query("""
        SELECT fd
        FROM FournisseurDemande fd
        JOIN FETCH fd.demandeAchat d
        JOIN FETCH fd.fournisseur f
        LEFT JOIN FETCH fd.lignes dl
        LEFT JOIN FETCH dl.ligneDemande ld
        LEFT JOIN FETCH ld.produit
        WHERE fd.id = :id
    """)
    Optional<FournisseurDemande> findCompletById(@Param("id") Integer id);
}
