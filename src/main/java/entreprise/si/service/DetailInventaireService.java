package entreprise.si.service;

import entreprise.si.model.DetailInventaire;
import entreprise.si.repository.DetailInventaireRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class DetailInventaireService {

    private final DetailInventaireRepository detailInventaireRepository;

    public DetailInventaireService(DetailInventaireRepository detailInventaireRepository) {
        this.detailInventaireRepository = detailInventaireRepository;
    }

    public List<DetailInventaire> findAll() {
        return detailInventaireRepository.findAll();
    }

    public List<DetailInventaire> findByInventaireId(Integer inventaireId) {
        return detailInventaireRepository.findByInventaireIdAvecProduits(inventaireId);
    }

    public Optional<DetailInventaire> findById(Integer id) {
        return detailInventaireRepository.findById(id);
    }

    public DetailInventaire save(DetailInventaire detailInventaire) {
        return detailInventaireRepository.save(detailInventaire);
    }

    public void deleteById(Integer id) {
        detailInventaireRepository.deleteById(id);
    }
}
