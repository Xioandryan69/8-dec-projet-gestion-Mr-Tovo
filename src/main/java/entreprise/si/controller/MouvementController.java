package entreprise.si.controller;

import entreprise.si.model.Mouvement;
import entreprise.si.service.DepartementService;
import entreprise.si.service.MouvementService;
import entreprise.si.service.UtilisateurService;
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
import entreprise.si.service.ProduitService;

@Controller
@RequestMapping("/mouvements")
public class MouvementController {

    private final MouvementService mouvementService;
    private final DepartementService departementService;
    private final UtilisateurService utilisateurService;
    private final ProduitService produitService;

    public MouvementController(MouvementService mouvementService,
                               DepartementService departementService,
                               UtilisateurService utilisateurService,
                               ProduitService produitService) {
        this.mouvementService = mouvementService;
        this.departementService = departementService;
        this.utilisateurService = utilisateurService;
        this.produitService = produitService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("mouvements", mouvementService.findAll());
        return "mouvements/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("mouvement", new Mouvement());
        addFormData(model);
         model.addAttribute("produits", produitService.findAll());
        return "mouvements/ajout";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Integer id, Model model) {
        model.addAttribute("mouvement", findMouvement(id));
        addFormData(model);
         model.addAttribute("produits", produitService.findAll());
        return "mouvements/form";
    }

    @PostMapping
    public String save(@ModelAttribute Mouvement mouvement) {
        mouvementService.save(mouvement);
        return "redirect:/mouvements";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Integer id, @ModelAttribute Mouvement mouvement) {
        Mouvement existing = findMouvement(id);
        BeanUtils.copyProperties(mouvement, existing, "id", "dateMouvement");
        mouvementService.save(existing);
        return "redirect:/mouvements";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Integer id) {
        mouvementService.deleteById(id);
        return "redirect:/mouvements";
    }

    private Mouvement findMouvement(Integer id) {
        return mouvementService.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Mouvement introuvable : " + id));
    }

    private void addFormData(Model model) {
        model.addAttribute("departements", departementService.findAll());
        model.addAttribute("utilisateurs", utilisateurService.findAll());
    }
}
