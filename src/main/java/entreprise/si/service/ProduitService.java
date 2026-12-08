package entreprise.si.service;

import entreprise.si.model.Produit;
import entreprise.si.repository.ProduitRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class ProduitService {

    private final ProduitRepository produitRepository;

    public ProduitService(ProduitRepository produitRepository) {
        this.produitRepository = produitRepository;
    }

    public List<Produit> findAll() {
        return produitRepository.findAll();
    }

    public Optional<Produit> findById(Integer id) {
        return produitRepository.findById(id);
    }

    public Produit save(Produit produit) {
        return produitRepository.save(produit);
    }

    public void deleteById(Integer id) {
        produitRepository.deleteById(id);
    }

    public List<Produit> findAllWithCategorie() {
        return produitRepository.findAllWithCategorie();
    }

    public Optional<Produit> findByIdWithCategorie(Integer id) {
        return produitRepository.findByIdWithCategorie(id);
    }

}
