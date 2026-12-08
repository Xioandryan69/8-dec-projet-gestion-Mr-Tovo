package entreprise.si.controller;

import entreprise.si.model.Utilisateur;
import entreprise.si.service.RoleService;
import entreprise.si.service.UtilisateurService;
import org.springframework.beans.BeanUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;

@Controller
@RequestMapping("/utilisateurs")
public class UtilisateurController {

    private final UtilisateurService utilisateurService;
    private final RoleService roleService;

    public UtilisateurController(UtilisateurService utilisateurService, RoleService roleService) {
        this.utilisateurService = utilisateurService;
        this.roleService = roleService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("utilisateurs", utilisateurService.findAll());
        return "utilisateurs/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("utilisateur", new Utilisateur());
        addFormData(model);
        return "utilisateurs/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Integer id, Model model) {
        model.addAttribute("utilisateur", findUtilisateur(id));
        addFormData(model);
        return "utilisateurs/form";
    }

    @PostMapping
    public String save(@ModelAttribute Utilisateur utilisateur) {
        utilisateurService.save(utilisateur);
        return "redirect:/utilisateurs";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Integer id, @ModelAttribute Utilisateur utilisateur) {
        Utilisateur existing = findUtilisateur(id);
        String nouveauMotDePasse = utilisateur.getMotDePasse();

        BeanUtils.copyProperties(utilisateur, existing, "id", "motDePasse", "dateCreation");
        if (StringUtils.hasText(nouveauMotDePasse)) {
            existing.setMotDePasse(nouveauMotDePasse);
        }

        utilisateurService.save(existing);
        return "redirect:/utilisateurs";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Integer id) {
        utilisateurService.deleteById(id);
        return "redirect:/utilisateurs";
    }

    private Utilisateur findUtilisateur(Integer id) {
        return utilisateurService.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Utilisateur introuvable : " + id));
    }

    private void addFormData(Model model) {
        model.addAttribute("roles", roleService.findAll());
    }
}
