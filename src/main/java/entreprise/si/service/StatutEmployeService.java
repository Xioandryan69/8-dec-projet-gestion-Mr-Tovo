package entreprise.si.service;

import entreprise.si.model.StatutEmploye;
import entreprise.si.repository.StatutEmployeRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class StatutEmployeService {

    private final StatutEmployeRepository statutEmployeRepository;

    public StatutEmployeService(StatutEmployeRepository statutEmployeRepository) {
        this.statutEmployeRepository = statutEmployeRepository;
    }

    public List<StatutEmploye> findAll() {
        return statutEmployeRepository.findAll();
    }

    public Optional<StatutEmploye> findById(Integer id) {
        return statutEmployeRepository.findById(id);
    }

    public StatutEmploye save(StatutEmploye statutEmploye) {
        return statutEmployeRepository.save(statutEmploye);
    }

    public void deleteById(Integer id) {
        statutEmployeRepository.deleteById(id);
    }
}
