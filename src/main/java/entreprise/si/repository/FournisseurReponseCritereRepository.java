package entreprise.si.repository;

import entreprise.si.model.FournisseurReponseCritere;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FournisseurReponseCritereRepository
        extends JpaRepository<FournisseurReponseCritere, Integer> {

    @Query("""
        SELECT frc
        FROM FournisseurReponseCritere frc
        JOIN FETCH frc.critere
        WHERE frc.detailFournisseurReponse.id IN :detailIds
    """)
    List<FournisseurReponseCritere> findByDetailReponseIds(@Param("detailIds") List<Integer> detailIds);
}
