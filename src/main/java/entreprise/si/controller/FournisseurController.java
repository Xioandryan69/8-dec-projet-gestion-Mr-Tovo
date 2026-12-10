package entreprise.si.controller;

import entreprise.si.model.Categorie;
import entreprise.si.model.DemandeAchat;
import entreprise.si.model.Fournisseur;
import entreprise.si.model.Ville;
import entreprise.si.service.FournisseurComparaisonIAService;
import entreprise.si.service.ErreurValidationGroqException;
import entreprise.si.service.CategorieService;
import entreprise.si.service.DemandeAchatService;
import entreprise.si.service.FournisseurService;
import entreprise.si.service.VilleService;
import entreprise.si.dto.ComparaisonIAResultDTO;
import entreprise.si.dto.CritereOptionDTO;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.server.ResponseStatusException;

@Controller
@RequestMapping("/fournisseurs")
public class FournisseurController {

    private final FournisseurService fournisseurService;
    private final CategorieService categorieService;
    private final VilleService villeService;
    private final DemandeAchatService demandeAchatService;
    private final FournisseurComparaisonIAService comparaisonIAService;

    public FournisseurController(FournisseurService fournisseurService,
                                 CategorieService categorieService,
                                 VilleService villeService,
                                 DemandeAchatService demandeAchatService,
                                 FournisseurComparaisonIAService comparaisonIAService) {
        this.fournisseurService = fournisseurService;
        this.categorieService = categorieService;
        this.villeService = villeService;
        this.demandeAchatService = demandeAchatService;
        this.comparaisonIAService = comparaisonIAService;
    }

    @GetMapping({"", "/", "/recherche", "/search", "/filtrer"})
    public String list(@RequestParam(required = false) String nom,
                       @RequestParam(required = false) Integer villeId,
                       @RequestParam(required = false) Integer categorieId,
                       @RequestParam(required = false) String statutRisque,
                       @RequestParam(defaultValue = "0") int pageNumber,
                       Model model) {
        Page<Fournisseur> page;
        try {
            page = fournisseurService.filtrer(
                    nom, villeId, categorieId, statutRisque, PageRequest.of(Math.max(0, pageNumber), 15));
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage());
        }
        List<Fournisseur> fournisseurs = page.getContent();
        model.addAttribute("fournisseurs", fournisseurs);
        model.addAttribute("page", page);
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
    public String comparaison(@PathVariable Integer demandeId,
                              @RequestParam(required = false) Long analyseId,
                              Model model) {
        DemandeAchat demande = demandeAchatService.getDemandeAvecLignes(demandeId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Demande d'achat introuvable : " + demandeId));
        List<CritereOptionDTO> criteres = comparaisonIAService.criteresDisponibles(demandeId);
        Optional<ComparaisonIAResultDTO> analyse = comparaisonIAService.trouverAnalyse(demandeId, analyseId);
        if (analyseId != null && analyse.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Analyse IA introuvable.");
        }
        model.addAttribute("demande", demande);
        model.addAttribute("criteres", criteres);
        model.addAttribute("criteresSelectionnes", analyse
                .map(ComparaisonIAResultDTO::criteresSelectionnes)
                .orElseGet(() -> criteres.stream().map(CritereOptionDTO::getId).toList()));
        model.addAttribute("analyse", analyse.orElse(null));
        return "fournisseurs/comparaison";
    }

    @PostMapping("/comparaison/{demandeId}/analyser")
    public String analyserComparaison(@PathVariable Integer demandeId,
                                      @RequestParam(required = false) List<Integer> critereIds,
                                      RedirectAttributes redirectAttributes) {
        try {
            ComparaisonIAResultDTO analyse = comparaisonIAService.analyser(demandeId, critereIds);
            return "redirect:/fournisseurs/comparaison/" + demandeId + "?analyseId=" + analyse.id();
        } catch (ErreurValidationGroqException exception) {
            redirectAttributes.addFlashAttribute("erreur", exception.getMessage());
            redirectAttributes.addFlashAttribute("jsonGroq", exception.getJsonEnvoye());
            return "redirect:/fournisseurs/comparaison/" + demandeId;
        } catch (IllegalArgumentException | IllegalStateException exception) {
            redirectAttributes.addFlashAttribute("erreur", exception.getMessage());
            return "redirect:/fournisseurs/comparaison/" + demandeId;
        }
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
