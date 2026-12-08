package entreprise.si.controller;

import entreprise.si.model.StatutUtilisateur;
import entreprise.si.service.StatutUtilisateurService;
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
@RequestMapping("/statuts-utilisateurs")
public class StatutUtilisateurController {

    private final StatutUtilisateurService statutUtilisateurService;

    public StatutUtilisateurController(StatutUtilisateurService statutUtilisateurService) {
        this.statutUtilisateurService = statutUtilisateurService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("statutsUtilisateurs", statutUtilisateurService.findAll());
        return "statuts-utilisateurs/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("statutUtilisateur", new StatutUtilisateur());
        return "statuts-utilisateurs/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Integer id, Model model) {
        model.addAttribute("statutUtilisateur", findStatutUtilisateur(id));
        return "statuts-utilisateurs/form";
    }

    @PostMapping
    public String save(@ModelAttribute StatutUtilisateur statutUtilisateur) {
        statutUtilisateurService.save(statutUtilisateur);
        return "redirect:/statuts-utilisateurs";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Integer id, @ModelAttribute StatutUtilisateur statutUtilisateur) {
        StatutUtilisateur existing = findStatutUtilisateur(id);
        BeanUtils.copyProperties(statutUtilisateur, existing, "id");
        statutUtilisateurService.save(existing);
        return "redirect:/statuts-utilisateurs";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Integer id) {
        statutUtilisateurService.deleteById(id);
        return "redirect:/statuts-utilisateurs";
    }

    private StatutUtilisateur findStatutUtilisateur(Integer id) {
        return statutUtilisateurService.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Statut utilisateur introuvable : " + id));
    }
}
