package entreprise.si.service;

import entreprise.si.model.Employe;
import entreprise.si.repository.EmployeRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class EmployeService {

    private final EmployeRepository employeRepository;

    public EmployeService(EmployeRepository employeRepository) {
        this.employeRepository = employeRepository;
    }

    public List<Employe> findAll() {
        return employeRepository.findAllAvecUtilisateur();
    }

    public Optional<Employe> findById(Integer id) {
        return employeRepository.findAvecUtilisateurById(id);
    }

    public Employe save(Employe employe) {
        return employeRepository.save(employe);
    }

    public boolean existsByMatriculeIgnoreCase(String matricule) {
        return employeRepository.existsByMatriculeIgnoreCase(matricule);
    }

    public boolean existsByMatriculeIgnoreCaseAndIdNot(String matricule, Integer id) {
        return employeRepository.existsByMatriculeIgnoreCaseAndIdNot(matricule, id);
    }

    public boolean existsByEmailIgnoreCase(String email) {
        return employeRepository.existsByEmailIgnoreCase(email);
    }

    public boolean existsByEmailIgnoreCaseAndIdNot(String email, Integer id) {
        return employeRepository.existsByEmailIgnoreCaseAndIdNot(email, id);
    }

    public boolean existsByUtilisateurIdAndIdNot(Integer utilisateurId, Integer id) {
        return employeRepository.existsByUtilisateurIdAndIdNot(utilisateurId, id);
    }

    public boolean existsByUtilisateurId(Integer utilisateurId) {
        return employeRepository.existsByUtilisateurId(utilisateurId);
    }

    public void deleteById(Integer id) {
        employeRepository.deleteById(id);
    }
}
