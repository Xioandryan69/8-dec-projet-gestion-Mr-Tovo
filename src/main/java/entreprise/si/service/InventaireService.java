package entreprise.si.service;

import entreprise.si.model.Inventaire;
import entreprise.si.repository.InventaireRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class InventaireService {

    private final InventaireRepository inventaireRepository;

    public InventaireService(InventaireRepository inventaireRepository) {
        this.inventaireRepository = inventaireRepository;
    }

    public List<Inventaire> findAll() {
        return inventaireRepository.findAllAvecRelations();
    }

    public Optional<Inventaire> findById(Integer id) {
        return inventaireRepository.findAvecRelationsById(id);
    }

    public Inventaire save(Inventaire inventaire) {
        return inventaireRepository.save(inventaire);
    }

    public void deleteById(Integer id) {
        inventaireRepository.deleteById(id);
    }
}
