package entreprise.si.service;

import entreprise.si.model.StatutUtilisateur;
import entreprise.si.repository.StatutUtilisateurRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class StatutUtilisateurService {

    private final StatutUtilisateurRepository statutUtilisateurRepository;

    public StatutUtilisateurService(StatutUtilisateurRepository statutUtilisateurRepository) {
        this.statutUtilisateurRepository = statutUtilisateurRepository;
    }

    public List<StatutUtilisateur> findAll() {
        return statutUtilisateurRepository.findAll();
    }

    public Optional<StatutUtilisateur> findById(Integer id) {
        return statutUtilisateurRepository.findById(id);
    }

    public StatutUtilisateur save(StatutUtilisateur statutUtilisateur) {
        return statutUtilisateurRepository.save(statutUtilisateur);
    }

    public void deleteById(Integer id) {
        statutUtilisateurRepository.deleteById(id);
    }
}
