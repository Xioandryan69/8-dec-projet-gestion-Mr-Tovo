package entreprise.si.service;

import entreprise.si.model.CategorieFournisseur;
import entreprise.si.model.Fournisseur;
import entreprise.si.repository.CategorieFournisseurRepository;
import entreprise.si.repository.FournisseurRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FournisseurService {

    private final FournisseurRepository fournisseurRepository;
    private final CategorieFournisseurRepository categorieFournisseurRepository;

    public FournisseurService(FournisseurRepository fournisseurRepository,
                              CategorieFournisseurRepository categorieFournisseurRepository) {
        this.fournisseurRepository = fournisseurRepository;
        this.categorieFournisseurRepository = categorieFournisseurRepository;
    }

    public List<Fournisseur> findAll() {
        return fournisseurRepository.findAllAvecCategories();
    }

    public Optional<Fournisseur> findById(Integer id) {
        return fournisseurRepository.findAvecCategoriesById(id);
    }

    @Transactional
    public Fournisseur save(Fournisseur fournisseur) {
        return fournisseurRepository.save(fournisseur);
    }

    @Transactional
    public void supprimerCategorie(Integer fournisseurId, Integer categorieId) {
        Fournisseur fournisseur = fournisseurRepository.findAvecCategoriesById(fournisseurId)
                .orElseThrow(() -> new IllegalArgumentException("Fournisseur introuvable : " + fournisseurId));
        fournisseur.getCategories().removeIf(cf -> cf.getCategorie() != null
                && cf.getCategorie().getId().equals(categorieId));
        fournisseurRepository.save(fournisseur);
    }

    @Transactional
    public void ajouterCategorie(Fournisseur fournisseur,
                                 entreprise.si.model.Categorie categorie) {
        CategorieFournisseur lien = new CategorieFournisseur();
        lien.setFournisseur(fournisseur);
        lien.setCategorie(categorie);
        categorieFournisseurRepository.save(lien);
    }

    @Transactional
    public void deleteById(Integer id) {
        fournisseurRepository.deleteById(id);
    }
}
