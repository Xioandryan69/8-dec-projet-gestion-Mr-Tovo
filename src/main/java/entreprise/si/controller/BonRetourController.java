package entreprise.si.controller;

import entreprise.si.dto.BonRetourForm;
import entreprise.si.model.BonRetour;
import entreprise.si.model.Utilisateur;
import entreprise.si.security.AuthInterceptor;
import entreprise.si.service.BonRetourService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/bons-retour")
public class BonRetourController {

    private final BonRetourService bonRetourService;

    public BonRetourController(BonRetourService bonRetourService) {
        this.bonRetourService = bonRetourService;
    }

    @GetMapping
    public String list(HttpSession session, Model model) {
        utilisateurConnecte(session);
        model.addAttribute("bonsRetour", bonRetourService.findAll());
        return "bons-retour/list";
    }

    @GetMapping("/nouveau")
    public String nouveau(@RequestParam Long bonLivraisonId,
                          @RequestParam(required = false) Long bonReceptionId,
                          HttpSession session,
                          Model model) {
        utilisateurConnecte(session);
        BonRetourForm form = new BonRetourForm();
        form.setBonLivraisonId(bonLivraisonId);
        form.setBonReceptionId(bonReceptionId);
        try {
            preparerFormulaire(model, form);
            return "bons-retour/form";
        } catch (IllegalArgumentException | IllegalStateException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage(), exception);
        }
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, HttpSession session, Model model) {
        utilisateurConnecte(session);
        model.addAttribute("bonRetour", trouverBonRetour(id));
        return "bons-retour/detail";
    }

    @GetMapping("/{id}/modifier")
    public String modifier(@PathVariable Long id, HttpSession session, Model model) {
        utilisateurConnecte(session);
        BonRetour retour = trouverBonRetour(id);
        BonRetourForm form = new BonRetourForm();
        form.setId(retour.getId());
        form.setBonLivraisonId(retour.getBonLivraison().getId());
        form.setBonReceptionId(retour.getBonReception() == null
                ? null : retour.getBonReception().getId());
        form.setDateRetour(retour.getDateRetour());
        form.setMotifGeneral(retour.getMotifGeneral());
        try {
            preparerFormulaire(model, form);
            return "bons-retour/form";
        } catch (IllegalArgumentException | IllegalStateException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage(), exception);
        }
    }

    @PostMapping
    public String enregistrer(@ModelAttribute BonRetourForm form,
                             HttpSession session,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        Utilisateur utilisateur = utilisateurConnecte(session);
        try {
            BonRetour retour = form.getId() == null
                    ? bonRetourService.creerDepuisLivraisonOuReception(
                            form.getBonLivraisonId(), form.getBonReceptionId(), form, utilisateur)
                    : bonRetourService.enregistrer(form, utilisateur);
            redirectAttributes.addFlashAttribute("succes", "Bon de retour enregistré.");
            return "redirect:/bons-retour/" + retour.getId();
        } catch (IllegalArgumentException | IllegalStateException exception) {
            model.addAttribute("erreur", exception.getMessage());
            try {
                preparerFormulaire(model, form);
            } catch (IllegalArgumentException | IllegalStateException preparationException) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, preparationException.getMessage(), preparationException);
            }
            return "bons-retour/form";
        }
    }

    @PostMapping("/{id}/valider")
    public String valider(@PathVariable Long id,
                          HttpSession session,
                          RedirectAttributes redirectAttributes) {
        try {
            BonRetour retour = bonRetourService.valider(id, utilisateurConnecte(session));
            redirectAttributes.addFlashAttribute("succes", "Bon de retour validé.");
            return "redirect:/bons-retour/" + retour.getId();
        } catch (IllegalArgumentException | IllegalStateException exception) {
            redirectAttributes.addFlashAttribute("erreur", exception.getMessage());
        } catch (ResponseStatusException exception) {
            redirectAttributes.addFlashAttribute("erreur", exception.getReason());
        }
        return "redirect:/bons-retour/" + id;
    }

    @PostMapping("/{id}/envoyer-email")
    public String envoyerEmail(@PathVariable Long id,
                               HttpSession session,
                               RedirectAttributes redirectAttributes) {
        utilisateurConnecte(session);
        try {
            bonRetourService.envoyerEmail(id);
            redirectAttributes.addFlashAttribute("succes", "Le bon de retour a été envoyé au fournisseur.");
        } catch (IllegalArgumentException | IllegalStateException exception) {
            redirectAttributes.addFlashAttribute("erreur", exception.getMessage());
        }
        return "redirect:/bons-retour/" + id;
    }

    @PostMapping("/{id}/cloturer")
    public String cloturer(@PathVariable Long id,
                           HttpSession session,
                           RedirectAttributes redirectAttributes) {
        utilisateurConnecte(session);
        try {
            bonRetourService.cloturer(id);
            redirectAttributes.addFlashAttribute("succes", "Bon de retour clôturé.");
        } catch (IllegalArgumentException | IllegalStateException exception) {
            redirectAttributes.addFlashAttribute("erreur", exception.getMessage());
        }
        return "redirect:/bons-retour/" + id;
    }

    @PostMapping("/{id}/annuler")
    public String annuler(@PathVariable Long id,
                          HttpSession session,
                          RedirectAttributes redirectAttributes) {
        utilisateurConnecte(session);
        try {
            bonRetourService.annuler(id);
            redirectAttributes.addFlashAttribute("succes", "Brouillon de retour annulé.");
        } catch (IllegalArgumentException | IllegalStateException exception) {
            redirectAttributes.addFlashAttribute("erreur", exception.getMessage());
        }
        return "redirect:/bons-retour/" + id;
    }

    private void preparerFormulaire(Model model, BonRetourForm form) {
        BonRetourService.BonRetourFormulaire formulaire =
                bonRetourService.preparerFormulaire(form);
        model.addAttribute("bonRetourForm", formulaire.form());
        model.addAttribute("bonLivraison", formulaire.livraison());
        model.addAttribute("bonReception", formulaire.reception());
    }

    private BonRetour trouverBonRetour(Long id) {
        return bonRetourService.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Bon de retour introuvable : " + id));
    }

    private Utilisateur utilisateurConnecte(HttpSession session) {
        Object value = session.getAttribute(AuthInterceptor.SESSION_USER_ATTRIBUTE);
        if (value instanceof Utilisateur utilisateur) {
            return utilisateur;
        }
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Connexion requise.");
    }
}
