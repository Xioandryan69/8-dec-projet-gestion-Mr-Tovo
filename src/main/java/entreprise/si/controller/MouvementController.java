package entreprise.si.controller;

import entreprise.si.model.DetailMouvement;
import entreprise.si.model.Mouvement;
import entreprise.si.model.Utilisateur;
import entreprise.si.security.AuthInterceptor;
import entreprise.si.service.DepartementService;
import entreprise.si.service.DetailMouvementService;
import entreprise.si.service.MouvementService;
import entreprise.si.service.ProduitService;
import entreprise.si.service.UtilisateurService;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.Set;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.BeanUtils;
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

@Controller
@RequestMapping("/mouvements")
public class MouvementController {

    private final MouvementService mouvementService;
    private final DetailMouvementService detailMouvementService;
    private final DepartementService departementService;
    private final UtilisateurService utilisateurService;
    private final ProduitService produitService;

    public MouvementController(MouvementService mouvementService,
                               DetailMouvementService detailMouvementService,
                               DepartementService departementService,
                               UtilisateurService utilisateurService,
                               ProduitService produitService) {
        this.mouvementService = mouvementService;
        this.detailMouvementService = detailMouvementService;
        this.departementService = departementService;
        this.utilisateurService = utilisateurService;
        this.produitService = produitService;
    }

    @GetMapping
    public String list(HttpSession session, Model model) {
        model.addAttribute("peutValider", peutValider(utilisateurConnecte(session)));
        model.addAttribute("mouvements", mouvementService.findAll());
        model.addAttribute("departements", departementService.findAll());
        return "mouvements/list";
    }

    @GetMapping("/{id}")
    public String details(@PathVariable Integer id, HttpSession session, Model model) {
        model.addAttribute("peutValider", peutValider(utilisateurConnecte(session)));
        model.addAttribute("mouvement", findMouvement(id));
        var details = detailMouvementService.findByMouvementId(id);
        model.addAttribute("details", details);
        model.addAttribute("totalQuantites",
                details.stream().mapToInt(DetailMouvement::getQuantite).sum());
        return "mouvements/list-detail";
    }

    @GetMapping("/new")
    public String createForm(HttpSession session, Model model) {
        utilisateurConnecte(session);
        model.addAttribute("mouvement", new Mouvement());
        addFormData(model);
        return "mouvements/ajout";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Integer id, HttpSession session, Model model) {
        utilisateurConnecte(session);
        Mouvement mouvement = findMouvement(id);
        verifierBrouillon(mouvement);
        model.addAttribute("mouvement", mouvement);
        model.addAttribute("detailsExistants", detailMouvementService.findByMouvementId(id).stream()
                .map(detail -> Map.of(
                        "id_produit", detail.getProduit().getId(),
                        "quantite", detail.getQuantite()))
                .toList());
        addFormData(model);
        return "mouvements/modif";
    }

    @PostMapping
    public String save(@ModelAttribute Mouvement mouvement,
                       @RequestParam("departement.id") Integer departementId,
                       @RequestParam(value = "id_departement_destination", required = false)
                           Integer departementDestinationId,
                       @RequestParam(value = "utilisateur.id", required = false) Integer utilisateurId,
                       @RequestParam(value = "produitIds", required = false) List<Integer> produitIds,
                       @RequestParam(value = "quantites", required = false) List<Integer> quantites,
                       HttpSession session) {
        utilisateurConnecte(session);
        mouvement.setDepartement(departementService.findById(departementId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Département introuvable : " + departementId)));
        appliquerDestination(mouvement, departementDestinationId);
        mouvement.setStatut("BROUILLON");

        if (utilisateurId != null) {
            mouvement.setUtilisateur(utilisateurService.findById(utilisateurId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Utilisateur introuvable : " + utilisateurId)));
        } else {
            mouvement.setUtilisateur(null);
        }

        Mouvement saved = mouvementService.save(mouvement);

        if (produitIds != null && quantites != null) {
            for (int i = 0; i < produitIds.size() && i < quantites.size(); i++) {
                Integer produitId = produitIds.get(i);
                Integer quantite = quantites.get(i);
                DetailMouvement detail = new DetailMouvement();
                detail.setMouvement(saved);
                detail.setProduit(produitService.findById(produitId)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND, "Produit introuvable : " + produitId)));
                detail.setQuantite(quantite);
                detailMouvementService.save(detail);
            }
        }

        return "redirect:/mouvements";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Integer id,
                         @ModelAttribute Mouvement mouvement,
                         @RequestParam("departement.id") Integer departementId,
                         @RequestParam(value = "id_departement_destination", required = false)
                             Integer departementDestinationId,
                         @RequestParam(value = "utilisateur.id", required = false) Integer utilisateurId,
                         @RequestParam(value = "produitIds", required = false) List<Integer> produitIds,
                         @RequestParam(value = "quantites", required = false) List<Integer> quantites,
                         HttpSession session) {
        utilisateurConnecte(session);
        Mouvement existing = findMouvement(id);
        verifierBrouillon(existing);
        BeanUtils.copyProperties(mouvement, existing, "id", "dateMouvement", "departement",
                "departementDestination", "utilisateur", "details", "statut");

        existing.setDepartement(departementService.findById(departementId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Département introuvable : " + departementId)));
        appliquerDestination(existing, departementDestinationId);

        if (utilisateurId != null) {
            existing.setUtilisateur(utilisateurService.findById(utilisateurId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Utilisateur introuvable : " + utilisateurId)));
        } else {
            existing.setUtilisateur(null);
        }

        Mouvement saved = mouvementService.save(existing);

        // Remplacer les détails existants
        for (DetailMouvement detail : detailMouvementService.findByMouvementId(id)) {
            detailMouvementService.deleteById(detail.getId());
        }

        if (produitIds != null && quantites != null) {
            for (int i = 0; i < produitIds.size() && i < quantites.size(); i++) {
                Integer produitId = produitIds.get(i);
                Integer quantite = quantites.get(i);
                DetailMouvement detail = new DetailMouvement();
                detail.setMouvement(saved);
                detail.setProduit(produitService.findById(produitId)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND, "Produit introuvable : " + produitId)));
                detail.setQuantite(quantite);
                detailMouvementService.save(detail);
            }
        }

        return "redirect:/mouvements";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Integer id, HttpSession session) {
        utilisateurConnecte(session);
        verifierBrouillon(findMouvement(id));
        mouvementService.deleteById(id);
        return "redirect:/mouvements";
    }

    @PostMapping("/{id}/valider")
    public String valider(@PathVariable Integer id, HttpSession session) {
        Utilisateur validateur = utilisateurConnecte(session);
        if (!peutValider(validateur)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Seul un administrateur ou un gestionnaire peut valider un mouvement.");
        }
        mouvementService.valider(id, validateur);
        return "redirect:/mouvements/" + id;
    }

    private Mouvement findMouvement(Integer id) {
        return mouvementService.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Mouvement introuvable : " + id));
    }

    private void addFormData(Model model) {
        model.addAttribute("departements", departementService.findAll());
        model.addAttribute("utilisateurs", utilisateurService.findAll());
        model.addAttribute("produits", produitService.findAll().stream()
                .map(produit -> Map.of(
                        "id", produit.getId(),
                        "libelle", produit.getLibelle()))
                .toList());
    }

    private Utilisateur utilisateurConnecte(HttpSession session) {
        Object value = session.getAttribute(AuthInterceptor.SESSION_USER_ATTRIBUTE);
        if (value instanceof Utilisateur utilisateur) {
            return utilisateur;
        }
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Connexion requise.");
    }

    private boolean peutValider(Utilisateur utilisateur) {
        String role = utilisateur == null || utilisateur.getRole() == null
                || utilisateur.getRole().getLibelle() == null
                    ? ""
                    : utilisateur.getRole().getLibelle().trim().toUpperCase(Locale.ROOT);
        return Set.of("ADMIN", "ADMINISTRATEUR", "GESTIONNAIRE").contains(role);
    }

    private void verifierBrouillon(Mouvement mouvement) {
        if (!"BROUILLON".equals(mouvement.getStatut())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Seul un mouvement brouillon peut être modifié ou supprimé.");
        }
    }

    private void appliquerDestination(Mouvement mouvement, Integer departementDestinationId) {
        if (!"TRANSFERT".equals(mouvement.getType())) {
            mouvement.setDepartementDestination(null);
            return;
        }
        if (departementDestinationId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Département de destination obligatoire.");
        }
        if (departementDestinationId.equals(mouvement.getDepartement().getId())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "La destination doit être différente du département source.");
        }
        mouvement.setDepartementDestination(departementService.findById(departementDestinationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Département destination introuvable : " + departementDestinationId)));
    }
}
