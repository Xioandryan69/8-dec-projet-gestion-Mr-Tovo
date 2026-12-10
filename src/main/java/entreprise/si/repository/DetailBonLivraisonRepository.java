package entreprise.si.repository;

import entreprise.si.model.DetailBonLivraison;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DetailBonLivraisonRepository extends JpaRepository<DetailBonLivraison, Long> {

    List<DetailBonLivraison> findByBonLivraisonId(Long bonLivraisonId);

    List<DetailBonLivraison> findByDetailBonCommandeId(Long detailBonCommandeId);
}
