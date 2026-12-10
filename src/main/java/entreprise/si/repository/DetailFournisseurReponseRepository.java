package entreprise.si.repository;

import entreprise.si.model.DetailFournisseurReponse;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DetailFournisseurReponseRepository
        extends JpaRepository<DetailFournisseurReponse, Long> {

    List<DetailFournisseurReponse> findByFournisseurReponseId(Long fournisseurReponseId);
}
