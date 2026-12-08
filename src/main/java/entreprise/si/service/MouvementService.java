package entreprise.si.service;

import entreprise.si.model.Mouvement;
import entreprise.si.repository.MouvementRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class MouvementService {

    private final MouvementRepository mouvementRepository;

    public MouvementService(MouvementRepository mouvementRepository) {
        this.mouvementRepository = mouvementRepository;
    }

    public List<Mouvement> findAll() {
        return mouvementRepository.findAllWithRelations();
    }

    public Optional<Mouvement> findById(Integer id) {
        return mouvementRepository.findByIdWithRelations(id);
    }

    public Mouvement save(Mouvement mouvement) {
        return mouvementRepository.save(mouvement);
    }

    public void deleteById(Integer id) {
        mouvementRepository.deleteById(id);
    }
}
