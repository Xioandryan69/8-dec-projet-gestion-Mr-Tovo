package entreprise.si.controller;

import entreprise.si.model.Categorie;
import entreprise.si.service.CategorieService;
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
@RequestMapping("/categories")
public class CategorieController {

    private final CategorieService categorieService;

    public CategorieController(CategorieService categorieService) {
        this.categorieService = categorieService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("categories", categorieService.findAll());
        return "categories/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("categorie", new Categorie());
        return "categories/ajout";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Integer id, Model model) {
        model.addAttribute("categorie", findCategorie(id));
        return "categories/modif";
    }

    @PostMapping
    public String save(@ModelAttribute Categorie categorie) {
        categorieService.save(categorie);
        return "redirect:/categories";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Integer id, @ModelAttribute Categorie categorie) {
        Categorie existing = findCategorie(id);
        BeanUtils.copyProperties(categorie, existing, "id");
        categorieService.save(existing);
        return "redirect:/categories";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Integer id) {
        categorieService.deleteById(id);
        return "redirect:/categories";
    }

    private Categorie findCategorie(Integer id) {
        return categorieService.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Catégorie introuvable : " + id));
    }
}
