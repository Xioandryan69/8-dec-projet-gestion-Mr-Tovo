package entreprise.si.repository;

import entreprise.si.model.DetailMouvement;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DetailMouvementRepository extends JpaRepository<DetailMouvement, Integer> {

    @Query("""
            SELECT d
            FROM DetailMouvement d
            LEFT JOIN FETCH d.produit
            WHERE d.mouvement.id = :mouvementId
            """)
    List<DetailMouvement> findByMouvementId(@Param("mouvementId") Integer mouvementId);
}
