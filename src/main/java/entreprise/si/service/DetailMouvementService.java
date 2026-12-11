package entreprise.si.service;

import entreprise.si.model.DetailMouvement;
import entreprise.si.repository.DetailMouvementRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class DetailMouvementService {

    private final DetailMouvementRepository detailMouvementRepository;

    public DetailMouvementService(DetailMouvementRepository detailMouvementRepository) {
        this.detailMouvementRepository = detailMouvementRepository;
    }

    public List<DetailMouvement> findAll() {
        return detailMouvementRepository.findAll();
    }

    public Optional<DetailMouvement> findById(Integer id) {
        return detailMouvementRepository.findById(id);
    }

    public List<DetailMouvement> findByMouvementId(Integer mouvementId) {
        return detailMouvementRepository.findByMouvementId(mouvementId);
    }

    public DetailMouvement save(DetailMouvement detailMouvement) {
        return detailMouvementRepository.save(detailMouvement);
    }

    public void deleteById(Integer id) {
        detailMouvementRepository.deleteById(id);
    }
}
