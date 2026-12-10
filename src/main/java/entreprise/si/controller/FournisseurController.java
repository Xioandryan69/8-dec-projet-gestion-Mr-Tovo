package entreprise.si.controller;

import entreprise.si.dto.FournisseurScoreDTO;
import entreprise.si.model.Categorie;
import entreprise.si.model.DemandeAchat;
import entreprise.si.model.Fournisseur;
import entreprise.si.model.Ville;
import entreprise.si.service.CategorieService;
import entreprise.si.service.DemandeAchatService;
import entreprise.si.service.FournisseurCritereService;
import entreprise.si.service.FournisseurService;
import entreprise.si.service.VilleService;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

@Controller
@RequestMapping("/fournisseurs")
public class FournisseurController {

    private final FournisseurService fournisseurService;
    private final CategorieService categorieService;
    private final VilleService villeService;
    private final DemandeAchatService demandeAchatService;
    private final FournisseurCritereService fournisseurCritereService;

    public FournisseurController(FournisseurService fournisseurService,
                                 CategorieService categorieService,
                                 VilleService villeService,
                                 DemandeAchatService demandeAchatService,
                                 FournisseurCritereService fournisseurCritereService) {
        this.fournisseurService = fournisseurService;
        this.categorieService = categorieService;
        this.villeService = villeService;
        this.demandeAchatService = demandeAchatService;
        this.fournisseurCritereService = fournisseurCritereService;
    }

    @GetMapping({"", "/", "/recherche", "/search", "/filtrer"})
    public String list(@RequestParam(required = false) String nom,
                       @RequestParam(required = false) Integer villeId,
                       @RequestParam(required = false) Integer categorieId,
                       @RequestParam(required = false) String statutRisque,
                       Model model) {
        List<Fournisseur> fournisseurs = fournisseurService.findAll().stream()
                .filter(f -> nom == null || nom.isBlank()
                        || f.getNom().toLowerCase(Locale.ROOT).contains(nom.trim().toLowerCase(Locale.ROOT)))
                .filter(f -> villeId == null || (f.getVille() != null
                        && villeId.equals(f.getVille().getId())))
                .filter(f -> categorieId == null || f.getCategories().stream()
                        .anyMatch(lien -> lien.getCategorie() != null
                                && categorieId.equals(lien.getCategorie().getId())))
                .filter(f -> statutRisque == null || statutRisque.isBlank()
                        || statutRisque.equalsIgnoreCase(f.getStatutRisque()))
                .toList();
        model.addAttribute("fournisseurs", fournisseurs);
        model.addAttribute("categories", categorieService.findAll());
        model.addAttribute("villes", villeService.findAll());
        model.addAttribute("nomRecherche", nom);
        model.addAttribute("villeSelectionnee", villeId);
        model.addAttribute("categorieSelectionnee", categorieId);
        model.addAttribute("statutSelectionne", statutRisque);
        return "fournisseurs/list";
    }

    @GetMapping({"/new", "/nouveau"})
    public String form(Model model) {
        Fournisseur fournisseur = new Fournisseur();
        model.addAttribute("fournisseur", fournisseur);
        addFormData(model);
        model.addAttribute("categoriesSelectionnees", List.of());
        return "fournisseurs/form";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Integer id, Model model) {
        model.addAttribute("fournisseur", findFournisseur(id));
        return "fournisseurs/detail";
    }

    @GetMapping({"/{id}/edit", "/{id}/modifier"})
    public String edit(@PathVariable Integer id, Model model) {
        Fournisseur fournisseur = findFournisseur(id);
        model.addAttribute("fournisseur", fournisseur);
        addFormData(model);
        model.addAttribute("categoriesSelectionnees", categoriesDe(fournisseur));
        return "fournisseurs/form";
    }

    @PostMapping
    public String save(@RequestParam String nom,
                       @RequestParam String email,
                       @RequestParam(required = false) String telephone,
                       @RequestParam(required = false) String adresse,
                       @RequestParam(required = false) Integer villeId,
                       @RequestParam(defaultValue = "NORMAL") String statutRisque,
                       @RequestParam(required = false) List<Integer> categorieIds,
                       @RequestParam(required = false) Integer categorieId,
                       Model model) {
        Fournisseur fournisseur = new Fournisseur();
        fournisseur.setNom(nom);
        fournisseur.setEmail(email);
        fournisseur.setTelephone(telephone);
        fournisseur.setAdresse(adresse);
        fournisseur.setStatutRisque(statutRisque);
        fournisseur.setVille(villeId == null ? null : findVille(villeId));
        try {
            fournisseurService.saveAvecCategories(fournisseur, categories(categorieIds, categorieId));
            return "redirect:/fournisseurs";
        } catch (IllegalArgumentException exception) {
            model.addAttribute("fournisseur", fournisseur);
            model.addAttribute("erreur", exception.getMessage());
            addFormData(model);
            model.addAttribute("categoriesSelectionnees", categories(categorieIds, categorieId));
            return "fournisseurs/form";
        }
    }

    @PostMapping({"/{id}", "/{id}/modifier"})
    public String update(@PathVariable Integer id,
                         @RequestParam String nom,
                         @RequestParam String email,
                         @RequestParam(required = false) String telephone,
                         @RequestParam(required = false) String adresse,
                         @RequestParam(required = false) Integer villeId,
                         @RequestParam(defaultValue = "NORMAL") String statutRisque,
                         @RequestParam(required = false) List<Integer> categorieIds,
                         @RequestParam(required = false) Integer categorieId,
                         Model model) {
        Fournisseur fournisseur = findFournisseur(id);
        fournisseur.setNom(nom);
        fournisseur.setEmail(email);
        fournisseur.setTelephone(telephone);
        fournisseur.setAdresse(adresse);
        fournisseur.setStatutRisque(statutRisque);
        fournisseur.setVille(villeId == null ? null : findVille(villeId));
        try {
            fournisseurService.saveAvecCategories(fournisseur, categories(categorieIds, categorieId));
            return "redirect:/fournisseurs";
        } catch (IllegalArgumentException exception) {
            model.addAttribute("fournisseur", fournisseur);
            model.addAttribute("erreur", exception.getMessage());
            addFormData(model);
            model.addAttribute("categoriesSelectionnees", categories(categorieIds, categorieId));
            return "fournisseurs/form";
        }
    }

    @PostMapping("/{id}/categories")
    public String ajouterCategorie(@PathVariable Integer id,
                                   @RequestParam Integer categorieId) {
        fournisseurService.ajouterCategorie(findFournisseur(id), findCategorie(categorieId));
        return "redirect:/fournisseurs/" + id + "/edit";
    }

    @PostMapping("/{id}/categories/{categorieId}/supprimer")
    public String supprimerCategorie(@PathVariable Integer id, @PathVariable Integer categorieId) {
        fournisseurService.supprimerCategorie(id, categorieId);
        return "redirect:/fournisseurs/" + id + "/edit";
    }

    @GetMapping("/ville/{id}")
    public String parVille(@PathVariable Integer id) {
        findVille(id);
        return "redirect:/fournisseurs?villeId=" + id;
    }

    @GetMapping("/categorie/{id}")
    public String parCategorie(@PathVariable Integer id) {
        findCategorie(id);
        return "redirect:/fournisseurs?categorieId=" + id;
    }

    @GetMapping({"/comparaison/{demandeId}", "/comparaison/{demandeId}/resultats"})
    public String comparaison(@PathVariable Integer demandeId, Model model) {
        DemandeAchat demande = demandeAchatService.getDemandeAvecLignes(demandeId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Demande d'achat introuvable : " + demandeId));
        List<FournisseurScoreDTO> resultats = fournisseurCritereService.evaluerFournisseurs(demande);
        model.addAttribute("demande", demande);
        model.addAttribute("resultats", resultats);
        model.addAttribute("nombreFournisseurs", resultats.size());
        return "fournisseurs/comparaison";
    }

    @PostMapping({"/{id}/delete", "/{id}/supprimer"})
    public String delete(@PathVariable Integer id) {
        fournisseurService.deleteById(id);
        return "redirect:/fournisseurs";
    }

    private Fournisseur findFournisseur(Integer id) {
        return fournisseurService.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Fournisseur introuvable : " + id));
    }

    private Ville findVille(Integer id) {
        return villeService.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Ville introuvable : " + id));
    }

    private Categorie findCategorie(Integer id) {
        return categorieService.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Catégorie introuvable : " + id));
    }

    private List<Integer> categories(List<Integer> categoryIds, Integer categoryId) {
        if (categoryIds == null || categoryIds.isEmpty()) {
            return categoryId == null ? List.of() : List.of(categoryId);
        }
        return categoryId == null ? categoryIds : java.util.stream.Stream
                .concat(categoryIds.stream(), java.util.stream.Stream.of(categoryId))
                .distinct()
                .toList();
    }

    private void addFormData(Model model) {
        model.addAttribute("categories", categorieService.findAll());
        model.addAttribute("villes", villeService.findAll());
    }

    private List<Integer> categoriesDe(Fournisseur fournisseur) {
        return fournisseur.getCategories().stream()
                .map(lien -> lien.getCategorie() == null ? null : lien.getCategorie().getId())
                .filter(java.util.Objects::nonNull)
                .toList();
    }
}
