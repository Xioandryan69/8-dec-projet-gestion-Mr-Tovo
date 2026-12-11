package entreprise.si.controller;

import entreprise.si.dto.BonReceptionForm;
import entreprise.si.model.BonReception;
import entreprise.si.model.Utilisateur;
import entreprise.si.security.AuthInterceptor;
import entreprise.si.service.BonReceptionService;
import entreprise.si.service.FactureService;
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
@RequestMapping("/bons-reception")
public class BonReceptionController {

    private final BonReceptionService bonReceptionService;
    private final FactureService factureService;

    public BonReceptionController(BonReceptionService bonReceptionService, FactureService factureService) {
        this.bonReceptionService = bonReceptionService;
        this.factureService = factureService;
    }

    @GetMapping
    public String list(HttpSession session, Model model) {
        utilisateurConnecte(session);
        model.addAttribute("bonsReception", bonReceptionService.findAll());
        return "bons-reception/list";
    }

    @GetMapping("/nouveau")
    public String nouveau(@RequestParam Long bonLivraisonId, HttpSession session, Model model) {
        utilisateurConnecte(session);
        var existante = bonReceptionService.trouverReceptionActive(bonLivraisonId);
        if (existante.isPresent()) {
            return existante.get().getStatut().equals("BROUILLON")
                    ? "redirect:/bons-reception/" + existante.get().getId() + "/modifier"
                    : "redirect:/bons-reception/" + existante.get().getId();
        }
        BonReceptionForm form = new BonReceptionForm();
        form.setBonLivraisonId(bonLivraisonId);
        try {
            preparerFormulaire(model, form);
            return "bons-reception/form";
        } catch (IllegalArgumentException | IllegalStateException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage(), exception);
        }
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, HttpSession session, Model model) {
        utilisateurConnecte(session);
        BonReception reception = trouverBonReception(id);
        model.addAttribute("bonReception", reception);
        model.addAttribute("lignesReception", bonReceptionService.lignesPourDetail(id));
        factureService.findByBonReceptionId(id).ifPresent(facture -> model.addAttribute("facture", facture));
        return "bons-reception/detail";
    }

    @GetMapping("/{id}/modifier")
    public String modifier(@PathVariable Long id, HttpSession session, Model model) {
        utilisateurConnecte(session);
        BonReception reception = trouverBonReception(id);
        BonReceptionForm form = new BonReceptionForm();
        form.setId(reception.getId());
        form.setBonLivraisonId(reception.getBonLivraison().getId());
        form.setDateArrive(reception.getDateArrive());
        form.setMotifGeneral(reception.getMotifGeneral());
        try {
            preparerFormulaire(model, form);
            return "bons-reception/form";
        } catch (IllegalArgumentException | IllegalStateException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage(), exception);
        }
    }

    @PostMapping
    public String enregistrer(@ModelAttribute BonReceptionForm form,
                              HttpSession session,
                              Model model,
                              RedirectAttributes redirectAttributes) {
        Utilisateur utilisateur = utilisateurConnecte(session);
        try {
            BonReception reception = bonReceptionService.enregistrer(form, utilisateur);
            redirectAttributes.addFlashAttribute("succes", "Bon de réception enregistré.");
            return "redirect:/bons-reception/" + reception.getId();
        } catch (IllegalArgumentException | IllegalStateException exception) {
            model.addAttribute("erreur", exception.getMessage());
            try {
                preparerFormulaire(model, form);
            } catch (IllegalArgumentException | IllegalStateException preparationException) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, preparationException.getMessage(), preparationException);
            }
            return "bons-reception/form";
        }
    }

    @PostMapping("/{id}/valider")
    public String valider(@PathVariable Long id,
                          HttpSession session,
                          RedirectAttributes redirectAttributes) {
        try {
            BonReception reception = bonReceptionService.valider(id, utilisateurConnecte(session));
            redirectAttributes.addFlashAttribute("succes",
                    "Réception validée avec le statut " + reception.getStatut() + ".");
        } catch (IllegalArgumentException | IllegalStateException exception) {
            redirectAttributes.addFlashAttribute("erreur", exception.getMessage());
        }
        return "redirect:/bons-reception/" + id;
    }

    @PostMapping("/{id}/annuler")
    public String annuler(@PathVariable Long id,
                          HttpSession session,
                          RedirectAttributes redirectAttributes) {
        utilisateurConnecte(session);
        try {
            bonReceptionService.annuler(id);
            redirectAttributes.addFlashAttribute("succes", "Bon de réception annulé.");
        } catch (IllegalArgumentException | IllegalStateException exception) {
            redirectAttributes.addFlashAttribute("erreur", exception.getMessage());
        }
        return "redirect:/bons-reception/" + id;
    }

    private void preparerFormulaire(Model model, BonReceptionForm form) {
        BonReceptionService.BonReceptionFormulaire formulaire =
                bonReceptionService.preparerFormulaire(form);
        model.addAttribute("bonReceptionForm", formulaire.form());
        model.addAttribute("bonLivraison", formulaire.livraison());
    }

    private BonReception trouverBonReception(Long id) {
        return bonReceptionService.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Bon de réception introuvable : " + id));
    }

    private Utilisateur utilisateurConnecte(HttpSession session) {
        Object value = session.getAttribute(AuthInterceptor.SESSION_USER_ATTRIBUTE);
        if (value instanceof Utilisateur utilisateur) {
            return utilisateur;
        }
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Connexion requise.");
    }
}
