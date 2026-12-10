package entreprise.si.controller;

import entreprise.si.dto.BonLivraisonForm;
import entreprise.si.model.BonLivraison;
import entreprise.si.model.Utilisateur;
import entreprise.si.security.AuthInterceptor;
import entreprise.si.service.BonLivraisonService;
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
@RequestMapping("/bons-livraison")
public class BonLivraisonController {

    private final BonLivraisonService bonLivraisonService;

    public BonLivraisonController(BonLivraisonService bonLivraisonService) {
        this.bonLivraisonService = bonLivraisonService;
    }

    @GetMapping
    public String list(HttpSession session, Model model) {
        utilisateurConnecte(session);
        model.addAttribute("bonsLivraison", bonLivraisonService.findAll());
        return "bons-livraison/list";
    }

    @GetMapping("/nouveau")
    public String nouveau(@RequestParam Long bonCommandeId, HttpSession session, Model model) {
        utilisateurConnecte(session);
        BonLivraisonForm form = new BonLivraisonForm();
        form.setBonCommandeId(bonCommandeId);
        try {
            preparerFormulaire(model, form);
            return "bons-livraison/form";
        } catch (IllegalArgumentException | IllegalStateException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage(), exception);
        }
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, HttpSession session, Model model) {
        utilisateurConnecte(session);
        model.addAttribute("bonLivraison", trouverBonLivraison(id));
        return "bons-livraison/detail";
    }

    @GetMapping("/{id}/modifier")
    public String modifier(@PathVariable Long id, HttpSession session, Model model) {
        utilisateurConnecte(session);
        BonLivraison livraison = trouverBonLivraison(id);
        BonLivraisonForm form = new BonLivraisonForm();
        form.setId(livraison.getId());
        form.setBonCommandeId(livraison.getBonCommande().getId());
        form.setDateLivraison(livraison.getDateLivraison());
        form.setObservation(livraison.getObservation());
        try {
            preparerFormulaire(model, form);
            return "bons-livraison/form";
        } catch (IllegalArgumentException | IllegalStateException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage(), exception);
        }
    }

    @PostMapping
    public String enregistrer(@ModelAttribute BonLivraisonForm form,
                              HttpSession session,
                              Model model,
                              RedirectAttributes redirectAttributes) {
        Utilisateur utilisateur = utilisateurConnecte(session);
        try {
            BonLivraison livraison = bonLivraisonService.enregistrer(form, utilisateur);
            redirectAttributes.addFlashAttribute("succes", "Bon de livraison enregistré.");
            return "redirect:/bons-livraison/" + livraison.getId();
        } catch (IllegalArgumentException | IllegalStateException exception) {
            model.addAttribute("erreur", exception.getMessage());
            try {
                preparerFormulaire(model, form);
            } catch (IllegalArgumentException | IllegalStateException preparationException) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, preparationException.getMessage(), preparationException);
            }
            return "bons-livraison/form";
        }
    }

    @PostMapping("/{id}/valider")
    public String valider(@PathVariable Long id,
                          HttpSession session,
                          RedirectAttributes redirectAttributes) {
        utilisateurConnecte(session);
        try {
            bonLivraisonService.valider(id);
            redirectAttributes.addFlashAttribute("succes", "Bon de livraison validé.");
        } catch (IllegalArgumentException | IllegalStateException exception) {
            redirectAttributes.addFlashAttribute("erreur", exception.getMessage());
        }
        return "redirect:/bons-livraison/" + id;
    }

    @PostMapping("/{id}/annuler")
    public String annuler(@PathVariable Long id,
                          HttpSession session,
                          RedirectAttributes redirectAttributes) {
        utilisateurConnecte(session);
        try {
            bonLivraisonService.annuler(id);
            redirectAttributes.addFlashAttribute("succes", "Bon de livraison annulé.");
        } catch (IllegalArgumentException | IllegalStateException exception) {
            redirectAttributes.addFlashAttribute("erreur", exception.getMessage());
        }
        return "redirect:/bons-livraison/" + id;
    }

    private void preparerFormulaire(Model model, BonLivraisonForm form) {
        BonLivraisonService.BonLivraisonFormulaire formulaire =
                bonLivraisonService.preparerFormulaire(form);
        model.addAttribute("bonLivraisonForm", formulaire.form());
        model.addAttribute("bonCommande", formulaire.commande());
    }

    private BonLivraison trouverBonLivraison(Long id) {
        return bonLivraisonService.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Bon de livraison introuvable : " + id));
    }

    private Utilisateur utilisateurConnecte(HttpSession session) {
        Object value = session.getAttribute(AuthInterceptor.SESSION_USER_ATTRIBUTE);
        if (value instanceof Utilisateur utilisateur) {
            return utilisateur;
        }
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Connexion requise.");
    }
}
