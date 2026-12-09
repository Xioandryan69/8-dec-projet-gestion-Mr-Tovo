package entreprise.si.controller;

import entreprise.si.model.DemandeAchat;
import entreprise.si.model.DemandeAchatCritere;
import entreprise.si.model.Critere;
import entreprise.si.model.Departement;
import entreprise.si.model.LigneDemande;
import entreprise.si.model.Produit;
import entreprise.si.model.Utilisateur;
import entreprise.si.controller.form.CritereForm;
import entreprise.si.controller.form.DemandeAchatForm;
import entreprise.si.controller.form.LigneDemandeForm;
import entreprise.si.repository.CritereRepository;
import entreprise.si.repository.StockRepository;
import entreprise.si.service.DemandeAchatService;
import entreprise.si.service.DepartementService;
import entreprise.si.service.ProduitService;
import entreprise.si.service.UtilisateurService;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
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
@RequestMapping("/demandes-achat")
public class DemandeAchatController {

    private final DemandeAchatService demandeAchatService;
    private final DepartementService departementService;
    private final UtilisateurService utilisateurService;
    private final ProduitService produitService;
    private final StockRepository stockRepository;
    private final CritereRepository critereRepository;

    public DemandeAchatController(DemandeAchatService demandeAchatService,
                                  DepartementService departementService,
                                  UtilisateurService utilisateurService,
                                  ProduitService produitService,
                                  StockRepository stockRepository,
                                  CritereRepository critereRepository) {
        this.demandeAchatService = demandeAchatService;
        this.departementService = departementService;
        this.utilisateurService = utilisateurService;
        this.produitService = produitService;
        this.stockRepository = stockRepository;
        this.critereRepository = critereRepository;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("demandes", demandeAchatService.findAll());
        model.addAttribute("stocksAlerte", stockRepository.findStocksEnAlerte());
        model.addAttribute("utilisateurs", utilisateurService.findAll());
        return "demandes-achat/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("demande", new DemandeAchatForm());
        addFormData(model);
        return "demandes-achat/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Integer id, Model model) {
        DemandeAchat demande = findDemande(id);
        if (!"BROUILLON".equals(demande.getStatut())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Seule une demande brouillon peut être modifiée.");
        }
        DemandeAchatForm form = new DemandeAchatForm();
        form.setId(demande.getId());
        form.setDepartementId(demande.getDepartement().getId());
        form.setUtilisateurId(demande.getUtilisateur().getId());
        form.setMotif(demande.getMotif());
        model.addAttribute("demande", form);
        addFormData(model);
        return "demandes-achat/form";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Integer id, Model model) {
        model.addAttribute("demande", findDemande(id));
        model.addAttribute("produits", produitService.findAll());
        model.addAttribute("criteres", critereRepository.findAll());
        model.addAttribute("ligneForm", new LigneDemandeForm());
        return "demandes-achat/detail";
    }

    @PostMapping
    public String save(@ModelAttribute("demande") DemandeAchatForm form) {
        List<LigneDemandeForm> lignesForm = form.getLignes() == null ? List.of() : form.getLignes();
        List<LigneDemande> lignes = lignesForm.stream()
                .map(this::convertirLigne)
                .filter(ligne -> ligne != null)
                .toList();
        DemandeAchat demande = demandeAchatService.creer(
                findDepartement(form.getDepartementId()),
                findUtilisateur(form.getUtilisateurId()),
                form.getMotif(),
                lignes);
        return "redirect:/demandes-achat/" + demande.getId();
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Integer id, @ModelAttribute("demande") DemandeAchatForm form) {
        DemandeAchat demande = findDemande(id);
        demande.setDepartement(findDepartement(form.getDepartementId()));
        demande.setUtilisateur(findUtilisateur(form.getUtilisateurId()));
        demande.setMotif(form.getMotif());
        demandeAchatService.save(demande);
        return "redirect:/demandes-achat/" + id;
    }

    @PostMapping("/{id}/lignes")
    public String ajouterLigne(@PathVariable Integer id,
                               @ModelAttribute("ligneForm") LigneDemandeForm form) {
        DemandeAchat demande = findDemande(id);
        LigneDemande ligne = convertirLigne(form);
        if (ligne == null) {
            throw new IllegalArgumentException("Le produit et sa quantité sont obligatoires.");
        }
        demandeAchatService.ajouterLigne(demande, ligne);
        return "redirect:/demandes-achat/" + id;
    }

    @PostMapping("/{id}/soumettre")
    public String soumettre(@PathVariable Integer id) {
        demandeAchatService.soumettreDemande(id);
        return "redirect:/demandes-achat/" + id;
    }

    @PostMapping("/{id}/valider")
    public String valider(@PathVariable Integer id) {
        demandeAchatService.validerDemande(id);
        return "redirect:/demandes-achat/" + id;
    }

    @PostMapping("/{id}/statut")
    public String changerStatut(@PathVariable Integer id,
                                @RequestParam String statut) {
        demandeAchatService.changerStatut(id, statut);
        return "redirect:/demandes-achat/" + id;
    }

    @PostMapping("/depuis-stock/{stockId}")
    public String creerDepuisAlerte(@PathVariable Integer stockId,
                                    @RequestParam Integer utilisateurId) {
        DemandeAchat demande = demandeAchatService.creerDepuisAlerteStock(stockId, utilisateurId);
        return "redirect:/demandes-achat/" + demande.getId();
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Integer id) {
        demandeAchatService.deleteById(id);
        return "redirect:/demandes-achat";
    }

    private DemandeAchat findDemande(Integer id) {
        return demandeAchatService.getDemandeAvecLignes(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Demande introuvable : " + id));
    }

    private Departement findDepartement(Integer id) {
        return departementService.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Département introuvable : " + id));
    }

    private Utilisateur findUtilisateur(Integer id) {
        return utilisateurService.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Utilisateur introuvable : " + id));
    }

    private Produit findProduit(Integer id) {
        return produitService.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Produit introuvable : " + id));
    }

    private void addFormData(Model model) {
        model.addAttribute("departements", departementService.findAll());
        model.addAttribute("utilisateurs", utilisateurService.findAll());
        model.addAttribute("produits", produitService.findAll());
        model.addAttribute("criteres", critereRepository.findAll());
    }

    private LigneDemande convertirLigne(LigneDemandeForm form) {
        if (form == null || (form.getProduitId() == null && form.getQuantiteDemandee() == null)) {
            return null;
        }
        if (form.getProduitId() == null || form.getQuantiteDemandee() == null) {
            throw new IllegalArgumentException("Chaque produit doit avoir une quantité demandée.");
        }

        LigneDemande ligne = new LigneDemande();
        ligne.setProduit(findProduit(form.getProduitId()));
        ligne.setQuantiteDemandee(form.getQuantiteDemandee());
        Set<Integer> selectedCriteria = new HashSet<>();
        if (form.getCriteres() != null) {
            for (CritereForm critereForm : form.getCriteres()) {
                if (critereForm.getCritereId() == null && isBlank(critereForm.getValeur())) {
                    continue;
                }
                if (critereForm.getCritereId() == null || isBlank(critereForm.getValeur())) {
                    throw new IllegalArgumentException("Chaque critère sélectionné doit avoir une valeur.");
                }
                if (critereForm.getValeur().trim().length() > 255) {
                    throw new IllegalArgumentException("La valeur d'un critère ne peut dépasser 255 caractères.");
                }
                if (!selectedCriteria.add(critereForm.getCritereId())) {
                    throw new IllegalArgumentException("Un critère ne peut être sélectionné qu'une fois par ligne.");
                }
                Critere critere = critereRepository.findById(critereForm.getCritereId())
                        .orElseThrow(() -> new IllegalArgumentException(
                                "Critère introuvable : " + critereForm.getCritereId()));
                DemandeAchatCritere demandeCritere = new DemandeAchatCritere();
                demandeCritere.setCritere(critere);
                demandeCritere.setValeur(critereForm.getValeur().trim());
                ligne.ajouterCritere(demandeCritere);
            }
        }
        return ligne;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
