package entreprise.si.controller;

import entreprise.si.model.Categorie;
import entreprise.si.model.Fournisseur;
import entreprise.si.model.Ville;
import entreprise.si.service.CategorieService;
import entreprise.si.service.FournisseurService;
import entreprise.si.service.VilleService;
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

    public FournisseurController(FournisseurService fournisseurService,
                                 CategorieService categorieService,
                                 VilleService villeService) {
        this.fournisseurService = fournisseurService;
        this.categorieService = categorieService;
        this.villeService = villeService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("fournisseurs", fournisseurService.findAll());
        return "fournisseurs/list";
    }

    @GetMapping("/new")
    public String form(Model model) {
        model.addAttribute("fournisseur", new Fournisseur());
        addFormData(model);
        return "fournisseurs/form";
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable Integer id, Model model) {
        model.addAttribute("fournisseur", findFournisseur(id));
        addFormData(model);
        return "fournisseurs/form";
    }

    @PostMapping
    public String save(@RequestParam String nom,
                       @RequestParam String email,
                       @RequestParam(required = false) String telephone,
                       @RequestParam(required = false) String adresse,
                       @RequestParam(required = false) Integer villeId,
                       @RequestParam(defaultValue = "NORMAL") String statutRisque,
                       @RequestParam(required = false) Integer categorieId) {
        Fournisseur fournisseur = new Fournisseur();
        fournisseur.setNom(nom);
        fournisseur.setEmail(email);
        fournisseur.setTelephone(telephone);
        fournisseur.setAdresse(adresse);
        fournisseur.setStatutRisque(statutRisque);
        if (villeId != null) {
            fournisseur.setVille(findVille(villeId));
        }
        fournisseur = fournisseurService.save(fournisseur);
        if (categorieId != null) {
            fournisseurService.ajouterCategorie(fournisseur, findCategorie(categorieId));
        }
        return "redirect:/fournisseurs";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Integer id,
                         @RequestParam String nom,
                         @RequestParam String email,
                         @RequestParam(required = false) String telephone,
                         @RequestParam(required = false) String adresse,
                         @RequestParam(required = false) Integer villeId,
                         @RequestParam(defaultValue = "NORMAL") String statutRisque,
                         @RequestParam(required = false) Integer categorieId) {
        Fournisseur fournisseur = findFournisseur(id);
        fournisseur.setNom(nom);
        fournisseur.setEmail(email);
        fournisseur.setTelephone(telephone);
        fournisseur.setAdresse(adresse);
        fournisseur.setStatutRisque(statutRisque);
        fournisseur.setVille(villeId == null ? null : findVille(villeId));
        fournisseur = fournisseurService.save(fournisseur);
        if (categorieId != null) {
            fournisseurService.ajouterCategorie(fournisseur, findCategorie(categorieId));
        }
        return "redirect:/fournisseurs";
    }

    @PostMapping("/{id}/categories")
    public String ajouterCategorie(@PathVariable Integer id,
                                   @RequestParam Integer categorieId) {
        Fournisseur fournisseur = findFournisseur(id);
        fournisseurService.ajouterCategorie(fournisseur, findCategorie(categorieId));
        return "redirect:/fournisseurs/" + id + "/edit";
    }

    @PostMapping("/{id}/delete")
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

    private void addFormData(Model model) {
        model.addAttribute("categories", categorieService.findAll());
        model.addAttribute("villes", villeService.findAll());
    }
}
