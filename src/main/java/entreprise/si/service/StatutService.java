package entreprise.si.service;

import entreprise.si.model.Statut;
import entreprise.si.repository.StatutRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class StatutService {

    private final StatutRepository statutRepository;

    public StatutService(StatutRepository statutRepository) {
        this.statutRepository = statutRepository;
    }

    public List<Statut> findAll() {
        return statutRepository.findAll();
    }

    public Optional<Statut> findById(Integer id) {
        return statutRepository.findById(id);
    }

    public List<Statut> findByDomaine(String domaine) {
        return statutRepository.findByDomaine(domaine);
    }

    public Statut save(Statut statut) {
        return statutRepository.save(statut);
    }

    public void deleteById(Integer id) {
        statutRepository.deleteById(id);
    }
}