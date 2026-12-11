package entreprise.si.controller;

import entreprise.si.dto.BonCommandeForm;
import entreprise.si.model.BonCommande;
import entreprise.si.model.DemandeAchat;
import entreprise.si.model.DetailBonCommande;
import entreprise.si.model.LigneDemande;
import entreprise.si.model.Utilisateur;
import entreprise.si.security.AuthInterceptor;
import entreprise.si.service.BonCommandeService;
import entreprise.si.service.FournisseurComparaisonIAService;
import entreprise.si.service.FournisseurService;
import jakarta.servlet.http.HttpSession;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
@RequestMapping("/bons-commande")
public class BonCommandeController {

    private static final List<String> STATUTS = List.of(
            "BROUILLON", "VALIDE", "ENVOYE", "PARTIELLEMENT_LIVRE", "LIVRE", "ANNULE");

    private final BonCommandeService bonCommandeService;
    private final FournisseurComparaisonIAService comparaisonIAService;
    private final FournisseurService fournisseurService;

    public BonCommandeController(BonCommandeService bonCommandeService,
                                 FournisseurComparaisonIAService comparaisonIAService,
                                 FournisseurService fournisseurService) {
        this.bonCommandeService = bonCommandeService;
        this.comparaisonIAService = comparaisonIAService;
        this.fournisseurService = fournisseurService;
    }

    @GetMapping
    public String list(@RequestParam(required = false) String statut,
                       @RequestParam(required = false) Integer fournisseurId,
                       HttpSession session,
                       Model model) {
        utilisateurConnecte(session);
        try {
            model.addAttribute("bonsCommande", bonCommandeService.findAll(statut, fournisseurId));
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage(), exception);
        }
        model.addAttribute("fournisseurs", fournisseurService.findAll());
        model.addAttribute("statuts", STATUTS);
        model.addAttribute("statutSelectionne", statut == null ? "" : statut);
        model.addAttribute("fournisseurSelectionne", fournisseurId);
        return "bons-commande/list";
    }

    @GetMapping("/nouveau")
    public String nouveau(@RequestParam(required = false) Integer reponseId,
                          @RequestParam(required = false) Integer demandeId,
                          HttpSession session,
                          Model model) {
        Utilisateur utilisateur = utilisateurConnecte(session);
        if (reponseId != null) {
            return nouveauDepuisReponse(reponseId, utilisateur, model);
        }

        BonCommandeForm form = new BonCommandeForm();
        form.setDemandeId(demandeId);
        if (demandeId != null) {
            DemandeAchat demande = bonCommandeService.findDemandeAvecLignes(demandeId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Demande d'achat introuvable."));
            if (!"VALIDEE".equals(demande.getStatut())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "La demande d'achat doit être validée.");
            }
            form.setLignes(creerLignesForm(demande.getLignes(), List.of()));
        }
        preparerFormulaire(model, form);
        return "bons-commande/form";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, HttpSession session, Model model) {
        utilisateurConnecte(session);
        model.addAttribute("bonCommande", trouverBonCommande(id));
        return "bons-commande/detail";
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable Long id, HttpSession session, Model model) {
        utilisateurConnecte(session);
        BonCommande commande = trouverBonCommande(id);
        if (!"BROUILLON".equals(commande.getStatut())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Seul un brouillon peut être modifié.");
        }
        DemandeAchat demande = bonCommandeService.findDemandeAvecLignes(commande.getDemandeAchat().getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Demande d'achat introuvable."));
        BonCommandeForm form = formDepuisCommande(commande, demande);
        preparerFormulaire(model, form);
        return "bons-commande/form";
    }

    @PostMapping
    public String enregistrer(@ModelAttribute BonCommandeForm form,
                              HttpSession session,
                              Model model,
                              RedirectAttributes redirectAttributes) {
        Utilisateur utilisateur = utilisateurConnecte(session);
        try {
            BonCommande commande;
            if (form.getReponseId() != null) {
                if (form.getReponseId() > Integer.MAX_VALUE) {
                    throw new IllegalArgumentException("Identifiant de réponse invalide.");
                }
                commande = bonCommandeService.creerDepuisReponse(
                        form.getReponseId().intValue(), utilisateur);
            } else {
                commande = bonCommandeService.creerManuel(form, utilisateur);
            }
            redirectAttributes.addFlashAttribute("succes", "Bon de commande enregistré.");
            return "redirect:/bons-commande/" + commande.getId();
        } catch (IllegalArgumentException | IllegalStateException exception) {
            if (form.getReponseId() != null) {
                redirectAttributes.addFlashAttribute("erreur", exception.getMessage());
                return "redirect:/bons-commande";
            }
            model.addAttribute("erreur", exception.getMessage());
            preparerFormulaire(model, form);
            return "bons-commande/form";
        }
    }

    @PostMapping("/{id}/valider")
    public String valider(@PathVariable Long id,
                          HttpSession session,
                          RedirectAttributes redirectAttributes) {
        try {
            bonCommandeService.valider(id, utilisateurConnecte(session));
            redirectAttributes.addFlashAttribute("succes", "Bon de commande validé.");
        } catch (IllegalArgumentException | IllegalStateException exception) {
            redirectAttributes.addFlashAttribute("erreur", exception.getMessage());
        }
        return "redirect:/bons-commande/" + id;
    }

    @PostMapping("/{id}/envoyer-email")
    public String envoyerEmail(@PathVariable Long id,
                               HttpSession session,
                               RedirectAttributes redirectAttributes) {
        utilisateurConnecte(session);
        try {
            bonCommandeService.envoyerEmail(id);
            redirectAttributes.addFlashAttribute("succes", "Le bon de commande a été envoyé au fournisseur.");
        } catch (IllegalArgumentException | IllegalStateException exception) {
            redirectAttributes.addFlashAttribute("erreur", exception.getMessage());
        }
        return "redirect:/bons-commande/" + id;
    }

    @PostMapping("/{id}/annuler")
    public String annuler(@PathVariable Long id,
                          HttpSession session,
                          RedirectAttributes redirectAttributes) {
        try {
            bonCommandeService.annuler(id, utilisateurConnecte(session));
            redirectAttributes.addFlashAttribute("succes", "Bon de commande annulé.");
        } catch (IllegalArgumentException | IllegalStateException exception) {
            redirectAttributes.addFlashAttribute("erreur", exception.getMessage());
        }
        return "redirect:/bons-commande/" + id;
    }

    private String nouveauDepuisReponse(Integer reponseId, Utilisateur utilisateur, Model model) {
        var existant = bonCommandeService.findByReponseId(reponseId.longValue());
        if (existant.isPresent()) {
            return "redirect:/bons-commande/" + existant.get().getId();
        }
        BonCommande apercu;
        try {
            apercu = bonCommandeService.preparerDepuisReponse(reponseId, utilisateur);
        } catch (IllegalArgumentException | IllegalStateException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage(), exception);
        }
        model.addAttribute("bonCommandeApercu", apercu);
        model.addAttribute("reponseId", reponseId);
        BonCommandeForm form = new BonCommandeForm();
        form.setReponseId(reponseId.longValue());
        model.addAttribute("bonCommandeForm", form);
        return "bons-commande/form";
    }

    private void preparerFormulaire(Model model, BonCommandeForm form) {
        model.addAttribute("bonCommandeForm", form);
        model.addAttribute("demandes", bonCommandeService.findDemandesValidees());
        model.addAttribute("fournisseurs", fournisseurService.findAll());
        model.addAttribute("fournisseurSelectionne", form.getFournisseurId() == null
                ? null
                : fournisseurService.findById(form.getFournisseurId()).orElse(null));
        if (form.getDemandeId() != null) {
            DemandeAchat demande = bonCommandeService.findDemandeAvecLignes(form.getDemandeId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Demande d'achat introuvable."));
            model.addAttribute("demandeSelectionnee", demande);
            model.addAttribute("analyseIA",
                    comparaisonIAService.trouverAnalyse(form.getDemandeId(), null).orElse(null));
            if (form.getLignes() == null || form.getLignes().isEmpty()) {
                form.setLignes(creerLignesForm(demande.getLignes(), List.of()));
            }
            model.addAttribute("lignesDemande", demande.getLignes());
        } else {
            model.addAttribute("analyseIA", null);
            model.addAttribute("lignesDemande", List.of());
        }
    }

    private BonCommandeForm formDepuisCommande(BonCommande commande, DemandeAchat demande) {
        BonCommandeForm form = new BonCommandeForm();
        form.setId(commande.getId());
        form.setDemandeId(demande.getId());
        form.setFournisseurId(commande.getFournisseur().getId());
        form.setDateCommande(commande.getDateCommande());
        form.setDateArriver(commande.getDateArriver());
        form.setObservation(commande.getObservation());
        form.setLignes(creerLignesForm(demande.getLignes(), commande.getDetails()));
        return form;
    }

    private List<BonCommandeForm.Ligne> creerLignesForm(
            List<LigneDemande> lignesDemande,
            List<DetailBonCommande> detailsCommande) {
        Map<Integer, DetailBonCommande> detailsParProduit = new HashMap<>();
        for (DetailBonCommande detail : detailsCommande) {
            detailsParProduit.put(detail.getProduit().getId(), detail);
        }
        return new java.util.ArrayList<>(lignesDemande.stream().map(ligneDemande -> {
            BonCommandeForm.Ligne ligneForm = new BonCommandeForm.Ligne();
            Integer produitId = ligneDemande.getProduit().getId();
            DetailBonCommande detail = detailsParProduit.get(produitId);
            ligneForm.setProduitId(produitId);
            ligneForm.setSelectionnee(detail != null || detailsCommande.isEmpty());
            ligneForm.setQuantite(detail == null
                    ? BigDecimal.valueOf(ligneDemande.getQuantite())
                    : detail.getQuantiteCommandee());
            ligneForm.setPrixUnitaire(detail == null ? null : detail.getPrixUnitaire());
            return ligneForm;
        }).toList());
    }

    private BonCommande trouverBonCommande(Long id) {
        return bonCommandeService.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Bon de commande introuvable : " + id));
    }

    private Utilisateur utilisateurConnecte(HttpSession session) {
        Object value = session.getAttribute(AuthInterceptor.SESSION_USER_ATTRIBUTE);
        if (value instanceof Utilisateur utilisateur) {
            return utilisateur;
        }
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Connexion requise.");
    }
}
