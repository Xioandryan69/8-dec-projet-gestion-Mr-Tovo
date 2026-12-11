package entreprise.si.controller;

import entreprise.si.model.DetailInventaire;
import entreprise.si.service.DetailInventaireService;
import entreprise.si.service.InventaireService;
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
@RequestMapping("/details-inventaires")
public class DetailInventaireController {

    private final DetailInventaireService detailInventaireService;
    private final InventaireService inventaireService;
    private final ProduitService produitService;

    public DetailInventaireController(DetailInventaireService detailInventaireService,
                                      InventaireService inventaireService,
                                      ProduitService produitService) {
        this.detailInventaireService = detailInventaireService;
        this.inventaireService = inventaireService;
        this.produitService = produitService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("detailInventaires", detailInventaireService.findAll());
        return "details-inventaires/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("detailInventaire", new DetailInventaire());
        addFormData(model);
        return "details-inventaires/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Integer id, Model model) {
        model.addAttribute("detailInventaire", findDetailInventaire(id));
        addFormData(model);
        return "details-inventaires/form";
    }

    @PostMapping
    public String save(@ModelAttribute DetailInventaire detailInventaire,
                       @org.springframework.web.bind.annotation.RequestParam("inventaire.id") Integer inventaireId,
                       @org.springframework.web.bind.annotation.RequestParam("produit.id") Integer produitId) {
        detailInventaire.setInventaire(inventaireService.findById(inventaireId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Inventaire introuvable")));
        detailInventaire.setProduit(produitService.findById(produitId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Produit introuvable")));
        detailInventaireService.save(detailInventaire);
        return "redirect:/details-inventaires";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Integer id, @ModelAttribute DetailInventaire detailInventaire,
                         @org.springframework.web.bind.annotation.RequestParam("inventaire.id") Integer inventaireId,
                         @org.springframework.web.bind.annotation.RequestParam("produit.id") Integer produitId) {
        DetailInventaire existing = findDetailInventaire(id);
        BeanUtils.copyProperties(detailInventaire, existing, "id", "ecart", "inventaire", "produit");
        existing.setInventaire(inventaireService.findById(inventaireId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Inventaire introuvable")));
        existing.setProduit(produitService.findById(produitId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Produit introuvable")));
        detailInventaireService.save(existing);
        return "redirect:/details-inventaires";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Integer id) {
        detailInventaireService.deleteById(id);
        return "redirect:/details-inventaires";
    }

    private DetailInventaire findDetailInventaire(Integer id) {
        return detailInventaireService.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Détail d'inventaire introuvable : " + id));
    }

    private void addFormData(Model model) {
        model.addAttribute("inventaires", inventaireService.findAll());
        model.addAttribute("produits", produitService.findAll());
    }
}
