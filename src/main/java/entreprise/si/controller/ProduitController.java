package entreprise.si.controller;

import entreprise.si.model.Produit;
import entreprise.si.service.CategorieService;
import entreprise.si.service.ProduitService;
import org.springframework.beans.BeanUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;
import entreprise.si.model.Categorie;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/produits")
public class ProduitController {

    private final ProduitService produitService;
    private final CategorieService categorieService;

    public ProduitController(ProduitService produitService, CategorieService categorieService) {
        this.produitService = produitService;
        this.categorieService = categorieService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("produits",
                produitService.findAllWithCategorie());

        return "produits/list";
    }
    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("produit", new Produit());
        addFormData(model);
        return "produits/ajout";
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable Integer id, Model model) {

        Produit produit = produitService.findByIdWithCategorie(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Produit introuvable"));

        model.addAttribute("produit", produit);
        addFormData(model);

        return "produits/modif";
    }

    @GetMapping("/{id}")
    public String details(@PathVariable Integer id, Model model) {
        Produit produit = produitService.findByIdWithCategorie(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Produit introuvable : " + id));
        model.addAttribute("produit", produit);
        return "produits/detail";
    }

    @PostMapping
    public String save(
            @ModelAttribute Produit produit,
            @RequestParam("categorie.id") Integer categorieId) {

        Categorie categorie = findCategorie(categorieId);
        produit.setCategorie(categorie);

        produitService.save(produit);

        return "redirect:/produits";
    }

    @PostMapping("/{id}")
    public String update(
            @PathVariable Integer id,
            @ModelAttribute Produit produit,
            @RequestParam("categorie.id") Integer categorieId) {

        Produit existing = findProduit(id);
        Categorie categorie = findCategorie(categorieId);

        existing.setLibelle(produit.getLibelle());
        existing.setDescription(produit.getDescription());
        existing.setCategorie(categorie);
        existing.setStatut(produit.getStatut());

        produitService.save(existing);

        return "redirect:/produits";
    }

    private Categorie findCategorie(Integer id) {
        return categorieService.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Catégorie introuvable : " + id));
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Integer id) {
        produitService.deleteById(id);
        return "redirect:/produits";
    }

    private Produit findProduit(Integer id) {
        return produitService.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Produit introuvable : " + id));
    }

    private void addFormData(Model model) {
        model.addAttribute("categories", categorieService.findAll());
    }
}
