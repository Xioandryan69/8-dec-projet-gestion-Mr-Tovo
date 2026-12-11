package entreprise.si.service;

import entreprise.si.model.Province;
import entreprise.si.repository.ProvinceRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class ProvinceService {

    private final ProvinceRepository provinceRepository;

    public ProvinceService(ProvinceRepository provinceRepository) {
        this.provinceRepository = provinceRepository;
    }

    public List<Province> findAll() {
        return provinceRepository.findAll();
    }

    public Optional<Province> findById(Integer id) {
        return provinceRepository.findById(id);
    }

    public Province save(Province province) {
        return provinceRepository.save(province);
    }

    public void deleteById(Integer id) {
        provinceRepository.deleteById(id);
    }
}
