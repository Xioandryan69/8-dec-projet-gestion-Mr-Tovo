package entreprise.si.service;

import entreprise.si.model.Ville;
import entreprise.si.repository.VilleRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class VilleService {

    private final VilleRepository villeRepository;

    public VilleService(VilleRepository villeRepository) {
        this.villeRepository = villeRepository;
    }

    public List<Ville> findAll() {
        return villeRepository.findAll();
    }

    public Optional<Ville> findById(Integer id) {
        return villeRepository.findById(id);
    }

    public List<Ville> findByProvinceId(Integer provinceId) {
        return villeRepository.findByProvinceId(provinceId);
    }

    public boolean existsByLibelleIgnoreCaseAndProvinceId(String libelle, Integer provinceId) {
        return villeRepository.existsByLibelleIgnoreCaseAndProvinceId(libelle, provinceId);
    }

    public Ville save(Ville ville) {
        return villeRepository.save(ville);
    }

    public void deleteById(Integer id) {
        villeRepository.deleteById(id);
    }
}