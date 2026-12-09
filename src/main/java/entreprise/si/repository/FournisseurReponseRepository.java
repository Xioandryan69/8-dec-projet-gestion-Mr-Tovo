package entreprise.si.repository;

import entreprise.si.model.FournisseurReponse;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FournisseurReponseRepository extends JpaRepository<FournisseurReponse, Integer> {

    @Query("""
        SELECT r
        FROM FournisseurReponse r
        JOIN FETCH r.fournisseurDemande fd
        JOIN FETCH fd.fournisseur
        LEFT JOIN FETCH r.lignes rl
        LEFT JOIN FETCH rl.ligneDemande ld
        LEFT JOIN FETCH ld.produit
        WHERE r.id = :id
    """)
    Optional<FournisseurReponse> findCompletById(@Param("id") Integer id);

    Optional<FournisseurReponse> findByFournisseurDemandeId(Integer fournisseurDemandeId);
}
