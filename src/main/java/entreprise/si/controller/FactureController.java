package entreprise.si.controller;

import entreprise.si.model.BonLivraison;
import entreprise.si.model.DetailBonCommande;
import entreprise.si.model.Facture;
import entreprise.si.model.Utilisateur;
import entreprise.si.security.AuthInterceptor;
import entreprise.si.service.FactureService;
import entreprise.si.service.FactureService.CreateFactureRequest;
import entreprise.si.service.FactureService.LigneFactureInput;
import jakarta.servlet.http.HttpSession;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/factures")
public class FactureController {

    private final FactureService factureService;

    public FactureController(FactureService factureService) {
        this.factureService = factureService;
    }

    private Utilisateur utilisateurConnecte(HttpSession session) {
        Utilisateur utilisateur = (Utilisateur) session.getAttribute(AuthInterceptor.SESSION_USER_ATTRIBUTE);
        if (utilisateur == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentification requise.");
        }
        return utilisateur;
    }

    @GetMapping
    public String list(HttpSession session, Model model) {
        utilisateurConnecte(session);
        model.addAttribute("factures", factureService.findAll());
        return "factures/list";
    }

    @GetMapping("/nouvelle")
    public String nouvelle(@RequestParam Long bonLivraisonId, HttpSession session, Model model) {
        utilisateurConnecte(session);
        try {
            BonLivraison bl = factureService.chargerBonLivraisonPourFacture(bonLivraisonId);
            model.addAttribute("bonLivraison", bl);
            model.addAttribute("bonCommande", bl.getBonCommande());
            // prepare default lines from commande
            List<LigneFactureInput> lignes = new ArrayList<>();
            for (DetailBonCommande dbc : bl.getBonCommande().getDetails()) {
                LigneFactureInput l = new LigneFactureInput();
                l.setProduitId(dbc.getProduit().getId());
                l.setQuantiteFacturee(dbc.getQuantiteCommandee());
                l.setPrixUnitaire(dbc.getPrixUnitaire());
                lignes.add(l);
            }
            model.addAttribute("lignesInitiales", lignes);
            return "factures/form";
        } catch (IllegalArgumentException | IllegalStateException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage(), e);
        }
    }

    @PostMapping
    public String creer(@RequestParam Long bonLivraisonId,
                        @RequestParam(required = false) String dateFacture,
                        @RequestParam(required = false) String dateEcheance,
                        @RequestParam(required = false) String observation,
                        @RequestParam(value = "produitId", required = false) List<Integer> produitIds,
                        @RequestParam(value = "quantiteFacturee", required = false) List<String> quantites,
                        @RequestParam(value = "prixUnitaire", required = false) List<String> prixs,
                        HttpSession session,
                        Model model,
                        RedirectAttributes redirectAttributes) {
        Utilisateur utilisateur = utilisateurConnecte(session);
        try {
            CreateFactureRequest req = new CreateFactureRequest();
            req.setBonLivraisonId(bonLivraisonId);
            if (dateFacture != null && !dateFacture.isBlank()) {
                req.setDateFacture(LocalDate.parse(dateFacture));
            }
            if (dateEcheance != null && !dateEcheance.isBlank()) {
                req.setDateEcheance(LocalDate.parse(dateEcheance));
            }
            req.setObservation(observation);
            List<LigneFactureInput> lignes = new ArrayList<>();
            if (produitIds != null) {
                for (int i = 0; i < produitIds.size(); i++) {
                    LigneFactureInput l = new LigneFactureInput();
                    l.setProduitId(produitIds.get(i));
                    l.setQuantiteFacturee(new BigDecimal(quantites.get(i)));
                    l.setPrixUnitaire(new BigDecimal(prixs.get(i)));
                    lignes.add(l);
                }
            }
            req.setLignes(lignes);
            Facture facture = factureService.creer(req, utilisateur);
            redirectAttributes.addFlashAttribute("succes", "Facture créée.");
            return "redirect:/factures/" + facture.getId();
        } catch (Exception e) {
            model.addAttribute("erreur", e.getMessage());
            try {
                BonLivraison bl = factureService.chargerBonLivraisonPourFacture(bonLivraisonId);
                model.addAttribute("bonLivraison", bl);
                model.addAttribute("bonCommande", bl.getBonCommande());
            } catch (Exception ignored) {}
            return "factures/form";
        }
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, HttpSession session, Model model) {
        utilisateurConnecte(session);
        Facture facture = factureService.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Facture introuvable."));
        model.addAttribute("facture", facture);
        return "factures/detail";
    }

    @PostMapping("/{id}/valider")
    public String valider(@PathVariable Long id, HttpSession session, RedirectAttributes redirectAttributes) {
        try {
            factureService.valider(id, utilisateurConnecte(session));
            redirectAttributes.addFlashAttribute("succes", "Facture validée.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/factures/" + id;
    }

    @PostMapping("/{id}/payer")
    public String payer(@PathVariable Long id, HttpSession session, RedirectAttributes redirectAttributes) {
        try {
            factureService.marquerPayee(id, utilisateurConnecte(session));
            redirectAttributes.addFlashAttribute("succes", "Facture marquée payée.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/factures/" + id;
    }
}
