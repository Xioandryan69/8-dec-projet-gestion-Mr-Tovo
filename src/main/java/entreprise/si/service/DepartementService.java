package entreprise.si.service;

import entreprise.si.model.Departement;
import entreprise.si.repository.DepartementRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class DepartementService {

    private final DepartementRepository departementRepository;

    public DepartementService(DepartementRepository departementRepository) {
        this.departementRepository = departementRepository;
    }

    public List<Departement> findAll() {
        return departementRepository.findAllAvecRelations();
    }

    public Optional<Departement> findById(Integer id) {
        return departementRepository.findById(id);
    }

    public Departement save(Departement departement) {
        return departementRepository.save(departement);
    }

    public boolean existsByCodeIgnoreCase(String code) {
        return departementRepository.existsByCodeIgnoreCase(code);
    }

    public boolean existsByCodeIgnoreCaseAndIdNot(String code, Integer id) {
        return departementRepository.existsByCodeIgnoreCaseAndIdNot(code, id);
    }

    public void deleteById(Integer id) {
        departementRepository.deleteById(id);
    }
}
