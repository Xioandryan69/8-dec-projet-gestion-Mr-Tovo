package entreprise.si.repository;

import entreprise.si.model.FournisseurReponse;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FournisseurReponseRepository extends JpaRepository<FournisseurReponse, Long> {

    @Query("""
        SELECT r
        FROM FournisseurReponse r
        JOIN FETCH r.fournisseurDemande fd
        JOIN FETCH fd.fournisseur
        JOIN FETCH fd.demandeAchat demande
        JOIN FETCH demande.departement
        LEFT JOIN FETCH r.lignes rl
        LEFT JOIN FETCH rl.ligneDemande ld
        LEFT JOIN FETCH ld.produit
        WHERE r.id = :id
    """)
    Optional<FournisseurReponse> findCompletById(@Param("id") Long id);

    Optional<FournisseurReponse> findByFournisseurDemandeId(Integer fournisseurDemandeId);

    @Query("""
        SELECT DISTINCT r
        FROM FournisseurReponse r
        JOIN FETCH r.fournisseurDemande fd
        JOIN FETCH fd.fournisseur
        LEFT JOIN FETCH r.lignes rl
        LEFT JOIN FETCH rl.ligneDemande ld
        WHERE fd.demandeAchat.id = :demandeId
    """)
    List<FournisseurReponse> findByDemandeIdAvecLignes(@Param("demandeId") Integer demandeId);
}
