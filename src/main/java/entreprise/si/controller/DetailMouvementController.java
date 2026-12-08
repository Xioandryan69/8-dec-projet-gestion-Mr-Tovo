package entreprise.si.controller;

import entreprise.si.model.DetailMouvement;
import entreprise.si.service.DetailMouvementService;
import entreprise.si.service.MouvementService;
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
@RequestMapping("/details-mouvements")
public class DetailMouvementController {

    private final DetailMouvementService detailMouvementService;
    private final MouvementService mouvementService;
    private final ProduitService produitService;

    public DetailMouvementController(DetailMouvementService detailMouvementService,
                                     MouvementService mouvementService,
                                     ProduitService produitService) {
        this.detailMouvementService = detailMouvementService;
        this.mouvementService = mouvementService;
        this.produitService = produitService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("detailMouvements", detailMouvementService.findAll());
        return "details-mouvements/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("detailMouvement", new DetailMouvement());
        addFormData(model);
        return "details-mouvements/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Integer id, Model model) {
        model.addAttribute("detailMouvement", findDetailMouvement(id));
        addFormData(model);
        return "details-mouvements/form";
    }

    @PostMapping
    public String save(@ModelAttribute DetailMouvement detailMouvement) {
        detailMouvementService.save(detailMouvement);
        return "redirect:/details-mouvements";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Integer id, @ModelAttribute DetailMouvement detailMouvement) {
        DetailMouvement existing = findDetailMouvement(id);
        BeanUtils.copyProperties(detailMouvement, existing, "id");
        detailMouvementService.save(existing);
        return "redirect:/details-mouvements";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Integer id) {
        detailMouvementService.deleteById(id);
        return "redirect:/details-mouvements";
    }

    private DetailMouvement findDetailMouvement(Integer id) {
        return detailMouvementService.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Détail de mouvement introuvable : " + id));
    }

    private void addFormData(Model model) {
        model.addAttribute("mouvements", mouvementService.findAll());
        model.addAttribute("produits", produitService.findAll());
    }
}
