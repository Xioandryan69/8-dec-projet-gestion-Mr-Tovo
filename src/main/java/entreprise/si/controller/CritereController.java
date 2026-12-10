package entreprise.si.controller;

import entreprise.si.model.Critere;
import entreprise.si.model.Utilisateur;
import entreprise.si.service.DemandeAchatCritereService;
import jakarta.servlet.http.HttpSession;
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
@RequestMapping("/criteres")
public class CritereController {

    private final DemandeAchatCritereService critereService;

    public CritereController(DemandeAchatCritereService critereService) {
        this.critereService = critereService;
    }

    @GetMapping
    public String list(Model model, HttpSession session) {
        verifierAdminOuManager(session);
        model.addAttribute("criteres", critereService.findAllCriteres());
        model.addAttribute("critere", new Critere());
        return "criteres/list";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Integer id, Model model, HttpSession session) {
        verifierAdminOuManager(session);
        model.addAttribute("criteres", critereService.findAllCriteres());
        model.addAttribute("critere", critereService.findCritere(id));
        return "criteres/list";
    }

    @PostMapping
    public String creer(@RequestParam String libelle, HttpSession session) {
        verifierAdminOuManager(session);
        Critere critere = new Critere();
        critere.setLibelle(libelle);
        critereService.saveCritere(critere);
        return "redirect:/criteres";
    }

    @PostMapping("/{id}")
    public String modifier(@PathVariable Integer id,
                           @RequestParam String libelle,
                           HttpSession session) {
        verifierAdminOuManager(session);
        critereService.modifierCritere(id, libelle);
        return "redirect:/criteres";
    }

    @PostMapping("/{id}/delete")
    public String supprimer(@PathVariable Integer id, HttpSession session) {
        verifierAdminOuManager(session);
        critereService.supprimerCritereStandard(id);
        return "redirect:/criteres";
    }

    private void verifierAdminOuManager(HttpSession session) {
        Object utilisateurSession = session.getAttribute("userConnecte");
        if (!(utilisateurSession instanceof Utilisateur utilisateur)
                || utilisateur.getRole() == null
                || utilisateur.getRole().getLibelle() == null) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Authentification requise pour gérer les critères.");
        }

        String role = utilisateur.getRole().getLibelle().trim().toUpperCase();
        if (!role.equals("ADMINISTRATEUR") && !role.equals("MANAGER")) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Seuls les rôles ADMIN et MANAGER peuvent gérer les critères.");
        }
    }
}
