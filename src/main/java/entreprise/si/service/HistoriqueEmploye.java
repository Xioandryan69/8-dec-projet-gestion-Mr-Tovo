package entreprise.si.service;

import entreprise.si.model.Historique;
import entreprise.si.repository.HistoriqueRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class HistoriqueEmploye {

    private final HistoriqueRepository historiqueRepository;

    public HistoriqueEmploye(HistoriqueRepository historiqueRepository) {
        this.historiqueRepository = historiqueRepository;
    }

    public List<Historique> findAll() {
        return historiqueRepository.findAll();
    }

    public Optional<Historique> findById(Integer id) {
        return historiqueRepository.findById(id);
    }

    public Historique save(Historique historique) {
        return historiqueRepository.save(historique);
    }

    public void deleteById(Integer id) {
        historiqueRepository.deleteById(id);
    }
}
