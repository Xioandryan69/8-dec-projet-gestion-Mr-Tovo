package entreprise.si.controller;

import entreprise.si.model.Inventaire;
import entreprise.si.service.DepartementService;
import entreprise.si.service.InventaireService;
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

@Controller
@RequestMapping("/inventaires")
public class InventaireController {

    private final InventaireService inventaireService;
    private final DepartementService departementService;
    private final UtilisateurService utilisateurService;

    public InventaireController(InventaireService inventaireService,
                                DepartementService departementService,
                                UtilisateurService utilisateurService) {
        this.inventaireService = inventaireService;
        this.departementService = departementService;
        this.utilisateurService = utilisateurService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("inventaires", inventaireService.findAll());
        model.addAttribute("departements", departementService.findAll());
        return "inventaires/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("inventaire", new Inventaire());
        addFormData(model);
        return "inventaires/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Integer id, Model model) {
        model.addAttribute("inventaire", findInventaire(id));
        addFormData(model);
        return "inventaires/form";
    }

    @PostMapping
    public String save(@ModelAttribute Inventaire inventaire) {
        inventaireService.save(inventaire);
        return "redirect:/inventaires";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Integer id, @ModelAttribute Inventaire inventaire) {
        Inventaire existing = findInventaire(id);
        BeanUtils.copyProperties(inventaire, existing, "id", "dateInventaire");
        inventaireService.save(existing);
        return "redirect:/inventaires";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Integer id) {
        inventaireService.deleteById(id);
        return "redirect:/inventaires";
    }

    private Inventaire findInventaire(Integer id) {
        return inventaireService.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Inventaire introuvable : " + id));
    }

    private void addFormData(Model model) {
        model.addAttribute("departements", departementService.findAll());
        model.addAttribute("utilisateurs", utilisateurService.findAll());
    }
}
