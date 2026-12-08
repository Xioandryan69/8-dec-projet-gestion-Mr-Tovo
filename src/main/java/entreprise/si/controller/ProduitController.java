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
        model.addAttribute("produits", produitService.findAll());
        return "produits/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("produit", new Produit());
        addFormData(model);
        return "produits/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Integer id, Model model) {
        model.addAttribute("produit", findProduit(id));
        addFormData(model);
        return "produits/form";
    }

    @PostMapping
    public String save(@ModelAttribute Produit produit) {
        produitService.save(produit);
        return "redirect:/produits";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Integer id, @ModelAttribute Produit produit) {
        Produit existing = findProduit(id);
        BeanUtils.copyProperties(produit, existing, "id", "dateCreation");
        produitService.save(existing);
        return "redirect:/produits";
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
