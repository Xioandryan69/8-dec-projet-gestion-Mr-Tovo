package entreprise.si.service;

import entreprise.si.model.Categorie;
import entreprise.si.model.CategorieFournisseur;
import entreprise.si.model.Fournisseur;
import entreprise.si.repository.CategorieRepository;
import entreprise.si.repository.FournisseurDemandeRepository;
import entreprise.si.repository.FournisseurRepository;
import entreprise.si.repository.VilleRepository;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FournisseurService {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final Set<String> STATUTS_RISQUE = Set.of("NORMAL", "A_RISQUE", "BLOQUE");

    private final FournisseurRepository fournisseurRepository;
    private final CategorieRepository categorieRepository;
    private final VilleRepository villeRepository;
    private final FournisseurDemandeRepository fournisseurDemandeRepository;

    public FournisseurService(FournisseurRepository fournisseurRepository,
                              CategorieRepository categorieRepository,
                              VilleRepository villeRepository,
                              FournisseurDemandeRepository fournisseurDemandeRepository) {
        this.fournisseurRepository = fournisseurRepository;
        this.categorieRepository = categorieRepository;
        this.villeRepository = villeRepository;
        this.fournisseurDemandeRepository = fournisseurDemandeRepository;
    }

    @Transactional(readOnly = true)
    public List<Fournisseur> findAll() {
        return fournisseurRepository.findAllAvecCategories();
    }

    @Transactional(readOnly = true)
    public Optional<Fournisseur> findById(Integer id) {
        return fournisseurRepository.findAvecCategoriesById(id);
    }

    @Transactional(readOnly = true)
    public List<Fournisseur> rechercherParNom(String nom) {
        return fournisseurRepository.rechercherParNom(nom == null ? "" : nom.trim());
    }

    @Transactional(readOnly = true)
    public List<Fournisseur> rechercherParVille(Integer villeId) {
        return fournisseurRepository.findByVilleId(villeId);
    }

    @Transactional(readOnly = true)
    public List<Fournisseur> rechercherParCategorie(Integer categorieId) {
        return fournisseurRepository.findByCategorieId(categorieId);
    }

    @Transactional(readOnly = true)
    public List<Fournisseur> rechercherParStatutRisque(String statut) {
        validerStatut(statut);
        return fournisseurRepository.rechercherParStatutRisque(statut.toUpperCase(Locale.ROOT));
    }

    @Transactional(readOnly = true)
    public Page<Fournisseur> filtrer(String nom,
                                     Integer villeId,
                                     Integer categorieId,
                                     String statutRisque,
                                     Pageable pageable) {
        if (statutRisque != null && !statutRisque.isBlank()) {
            validerStatut(statutRisque);
        }
        String nomNormalise = nom == null ? "" : nom.trim().toLowerCase(Locale.ROOT);
        Page<Integer> ids = fournisseurRepository.pageIdsFiltres(
                nomNormalise.isEmpty() ? null : nomNormalise,
                villeId,
                categorieId,
                statutRisque == null || statutRisque.isBlank()
                        ? null : statutRisque.trim().toUpperCase(Locale.ROOT),
                pageable);
        if (ids.getContent().isEmpty()) {
            return new PageImpl<>(List.of(), pageable, ids.getTotalElements());
        }
        Map<Integer, Fournisseur> fournisseursParId =
                fournisseurRepository.findWithCategoriesByIdIn(ids.getContent()).stream()
                        .collect(Collectors.toMap(Fournisseur::getId, fournisseur -> fournisseur));
        return ids.map(fournisseursParId::get);
    }

    @Transactional
    public Fournisseur save(Fournisseur fournisseur) {
        validerFournisseur(fournisseur);
        return fournisseurRepository.save(fournisseur);
    }

    @Transactional
    public Fournisseur saveAvecCategories(Fournisseur fournisseur, List<Integer> categorieIds) {
        Fournisseur sauvegarde = save(fournisseur);
        remplacerCategories(sauvegarde.getId(), categorieIds);
        return fournisseurRepository.findAvecCategoriesById(sauvegarde.getId())
                .orElseThrow(() -> new IllegalStateException(
                        "Le fournisseur enregistré est introuvable."));
    }

    @Transactional
    public void remplacerCategories(Integer fournisseurId, List<Integer> categorieIds) {
        Fournisseur fournisseur = fournisseurRepository.findAvecCategoriesById(fournisseurId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Fournisseur introuvable : " + fournisseurId));
        Set<Integer> ids = categorieIds == null
                ? Set.of()
                : new LinkedHashSet<>(categorieIds);
        for (Integer id : ids) {
            if (id == null || !categorieRepository.existsById(id)) {
                throw new IllegalArgumentException("Catégorie introuvable : " + id);
            }
        }

        fournisseur.getCategories().clear();
        for (Integer id : ids) {
            CategorieFournisseur lien = new CategorieFournisseur();
            lien.setFournisseur(fournisseur);
            lien.setCategorie(categorieRepository.getReferenceById(id));
            fournisseur.getCategories().add(lien);
        }
        fournisseurRepository.save(fournisseur);
    }

    @Transactional
    public void supprimerCategorie(Integer fournisseurId, Integer categorieId) {
        Fournisseur fournisseur = fournisseurRepository.findAvecCategoriesById(fournisseurId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Fournisseur introuvable : " + fournisseurId));
        fournisseur.getCategories().removeIf(lien -> lien.getCategorie() != null
                && lien.getCategorie().getId().equals(categorieId));
    }

    @Transactional
    public void ajouterCategorie(Fournisseur fournisseur, Categorie categorie) {
        if (fournisseur == null || fournisseur.getId() == null) {
            throw new IllegalArgumentException("Le fournisseur doit être enregistré avant ses catégories.");
        }
        if (categorie == null || categorie.getId() == null
                || !categorieRepository.existsById(categorie.getId())) {
            throw new IllegalArgumentException("Catégorie introuvable.");
        }
        Fournisseur persiste = fournisseurRepository.findAvecCategoriesById(fournisseur.getId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Fournisseur introuvable : " + fournisseur.getId()));
        boolean dejaLiee = persiste.getCategories().stream()
                .anyMatch(lien -> lien.getCategorie() != null
                        && lien.getCategorie().getId().equals(categorie.getId()));
        if (!dejaLiee) {
            CategorieFournisseur lien = new CategorieFournisseur();
            lien.setFournisseur(persiste);
            lien.setCategorie(categorieRepository.getReferenceById(categorie.getId()));
            persiste.getCategories().add(lien);
        }
    }

    @Transactional
    public void deleteById(Integer id) {
        Fournisseur fournisseur = fournisseurRepository.findAvecCategoriesById(id)
                .orElseThrow(() -> new IllegalArgumentException("Fournisseur introuvable : " + id));
        if (fournisseurDemandeRepository.existsByFournisseur_Id(id)) {
            throw new IllegalStateException(
                    "Ce fournisseur est référencé par une demande; sa suppression est interdite.");
        }
        fournisseurRepository.delete(fournisseur);
    }

    private void validerFournisseur(Fournisseur fournisseur) {
        if (fournisseur == null) {
            throw new IllegalArgumentException("Les informations du fournisseur sont obligatoires.");
        }
        if (fournisseur.getNom() == null || fournisseur.getNom().isBlank()) {
            throw new IllegalArgumentException("Le nom du fournisseur est obligatoire.");
        }
        fournisseur.setNom(fournisseur.getNom().trim());
        if (fournisseur.getEmail() == null
                || !EMAIL_PATTERN.matcher(fournisseur.getEmail().trim()).matches()) {
            throw new IllegalArgumentException("L'adresse e-mail du fournisseur est invalide.");
        }
        fournisseur.setEmail(fournisseur.getEmail().trim());
        boolean emailUtilise = fournisseur.getId() == null
                ? fournisseurRepository.existsByEmailIgnoreCase(fournisseur.getEmail())
                : fournisseurRepository.existsByEmailIgnoreCaseAndIdNot(
                        fournisseur.getEmail(), fournisseur.getId());
        if (emailUtilise) {
            throw new IllegalArgumentException("Cette adresse e-mail est déjà utilisée.");
        }
        validerStatut(fournisseur.getStatutRisque());
        fournisseur.setStatutRisque(fournisseur.getStatutRisque().toUpperCase(Locale.ROOT));
        if (fournisseur.getVille() != null && !villeRepository.existsById(fournisseur.getVille().getId())) {
            throw new IllegalArgumentException("La ville sélectionnée n'existe pas.");
        }
    }

    private void validerStatut(String statut) {
        if (statut == null || !STATUTS_RISQUE.contains(statut.toUpperCase(Locale.ROOT))) {
            throw new IllegalArgumentException("Statut de risque invalide : " + statut);
        }
    }
}
