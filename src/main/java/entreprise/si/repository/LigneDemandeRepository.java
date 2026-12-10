package entreprise.si.repository;

import entreprise.si.model.LigneDemande;
import java.util.Optional;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LigneDemandeRepository extends JpaRepository<LigneDemande, Integer> {

    @Query("""
        SELECT ld
        FROM LigneDemande ld
        JOIN FETCH ld.demandeAchat d
        JOIN FETCH ld.produit p
        LEFT JOIN FETCH p.categorie
        LEFT JOIN FETCH ld.criteres dc
        LEFT JOIN FETCH dc.critere
        WHERE ld.id = :id
    """)
    Optional<LigneDemande> findCompleteById(@Param("id") Integer id);

    @Query("""
        SELECT DISTINCT ld
        FROM LigneDemande ld
        JOIN FETCH ld.produit p
        LEFT JOIN FETCH p.categorie
        LEFT JOIN FETCH ld.criteres dc
        LEFT JOIN FETCH dc.critere
        WHERE ld.demandeAchat.id = :demandeId
    """)
    List<LigneDemande> findCompletesByDemandeId(@Param("demandeId") Integer demandeId);
}
