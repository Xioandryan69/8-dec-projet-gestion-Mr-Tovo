package entreprise.si.controller;

import entreprise.si.model.DemandeAchat;
import entreprise.si.model.Departement;
import entreprise.si.model.LigneDemande;
import entreprise.si.model.Produit;
import entreprise.si.model.Utilisateur;
import entreprise.si.repository.StockRepository;
import entreprise.si.service.DemandeAchatService;
import entreprise.si.service.DemandeAchatCritereService;
import entreprise.si.service.LivraisonService;
import entreprise.si.service.SatisfactionStockService;
import entreprise.si.service.DepartementService;
import entreprise.si.service.ProduitService;
import entreprise.si.service.UtilisateurService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.ArrayList;

@Controller
@RequestMapping("/demandes-achat")
public class DemandeAchatController {

    private final DemandeAchatService demandeAchatService;
    private final DepartementService departementService;
    private final UtilisateurService utilisateurService;
    private final ProduitService produitService;
    private final StockRepository stockRepository;
    private final DemandeAchatCritereService demandeAchatCritereService;
    private final LivraisonService livraisonService;
    private final SatisfactionStockService satisfactionStockService;

    public DemandeAchatController(DemandeAchatService demandeAchatService,
                                  DepartementService departementService,
                                  UtilisateurService utilisateurService,
                                  ProduitService produitService,
                                  StockRepository stockRepository,
                                  DemandeAchatCritereService demandeAchatCritereService,
                                  LivraisonService livraisonService,
                                  SatisfactionStockService satisfactionStockService) {
        this.demandeAchatService = demandeAchatService;
        this.departementService = departementService;
        this.utilisateurService = utilisateurService;
        this.produitService = produitService;
        this.stockRepository = stockRepository;
        this.demandeAchatCritereService = demandeAchatCritereService;
        this.livraisonService = livraisonService;
        this.satisfactionStockService = satisfactionStockService;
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
        model.addAttribute("demande", new DemandeAchat());
        addFormData(model);
        return "demandes-achat/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Integer id, Model model) {
        model.addAttribute("demande", findDemande(id));
        addFormData(model);
        return "demandes-achat/form";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Integer id, Model model) {
        DemandeAchat demande = findDemande(id);
        for (LigneDemande ligne : demande.getLignes()) {
            ligne.setCriteres(new ArrayList<>(
                    demandeAchatCritereService.findCriteresLigne(ligne.getId())));
        }
        model.addAttribute("demande", demande);
        model.addAttribute("produits", produitService.findAll());
        model.addAttribute("utilisateurs", utilisateurService.findAll());
        model.addAttribute("criteres", demandeAchatCritereService.findAllCriteres());
        return "demandes-achat/detail";
    }

    @PostMapping
    public String save(@RequestParam Integer departementId,
                       @RequestParam Integer utilisateurId,
                       @RequestParam String motif,
                       @RequestParam(required = false) Integer produitId,
                       @RequestParam(required = false) Integer quantite,
                       @RequestParam(required = false) List<String> critereLibelles,
                       @RequestParam(required = false) List<String> critereValeurs) {
        DemandeAchat demande = new DemandeAchat();
        demande.setDepartement(findDepartement(departementId));
        demande.setUtilisateur(findUtilisateur(utilisateurId));
        demande.setMotif(motif);
        demande = demandeAchatService.save(demande);

        if (produitId != null && quantite != null) {
            LigneDemande ligne = new LigneDemande();
            ligne.setProduit(findProduit(produitId));
            ligne.setQuantite(quantite);
            demande = demandeAchatService.ajouterLigne(demande, ligne);

            if (critereLibelles != null && critereValeurs != null) {
                LigneDemande ligneEnregistree = demande.getLignes().stream()
                        .filter(item -> item.getProduit().getId().equals(produitId))
                        .findFirst()
                        .orElseThrow(() -> new IllegalStateException(
                                "Impossible de récupérer la ligne ajoutée."));
                for (int i = 0; i < critereLibelles.size(); i++) {
                    String libelle = critereLibelles.get(i).trim();
                    String valeur = i < critereValeurs.size() ? critereValeurs.get(i).trim() : "";
                    if (!libelle.isBlank() && !valeur.isBlank()) {
                        entreprise.si.model.Critere critere =
                                demandeAchatCritereService.creerOuRecupererCritere(libelle);
                        demandeAchatCritereService.ajouterCritere(
                                ligneEnregistree.getId(), critere.getId(), valeur);
                    }
                }
            }
        }
        return "redirect:/demandes-achat/" + demande.getId();
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Integer id,
                         @RequestParam Integer departementId,
                         @RequestParam Integer utilisateurId,
                         @RequestParam String motif) {
        DemandeAchat demande = findDemande(id);
        demande.setDepartement(findDepartement(departementId));
        demande.setUtilisateur(findUtilisateur(utilisateurId));
        demande.setMotif(motif);
        demandeAchatService.save(demande);
        return "redirect:/demandes-achat/" + id;
    }

    @PostMapping("/{id}/lignes")
    public String ajouterLigne(@PathVariable Integer id,
                               @RequestParam Integer produitId,
                               @RequestParam Integer quantite) {
        DemandeAchat demande = findDemande(id);
        LigneDemande ligne = new LigneDemande();
        ligne.setProduit(findProduit(produitId));
        ligne.setQuantite(quantite);
        demandeAchatService.ajouterLigne(demande, ligne);
        return "redirect:/demandes-achat/" + id;
    }

    @PostMapping("/lignes/{ligneId}/criteres")
    public String ajouterCritere(@PathVariable Integer ligneId,
                                 @RequestParam Integer demandeId,
                                 @RequestParam Integer critereId,
                                 @RequestParam String valeur) {
        demandeAchatCritereService.ajouterCritere(ligneId, critereId, valeur);
        return "redirect:/demandes-achat/" + demandeId;
    }

    @PostMapping("/api/lignes/{ligneId}/criteres")
    @org.springframework.web.bind.annotation.ResponseBody
    public ResponseEntity<Map<String, Object>> ajouterCritereAjax(
            @PathVariable Integer ligneId,
            @RequestParam Integer critereId,
            @RequestParam String valeur) {
        entreprise.si.model.DemandeAchatCritere lien =
                demandeAchatCritereService.ajouterCritere(ligneId, critereId, valeur);
        return ResponseEntity.ok(Map.of(
                "id", lien.getId(),
                "libelle", lien.getCritere().getLibelle(),
                "valeur", lien.getValeur()));
    }

    @PostMapping("/api/criteres")
    @org.springframework.web.bind.annotation.ResponseBody
    public ResponseEntity<Map<String, Object>> creerCritereAjax(
            @RequestParam String libelle) {
        entreprise.si.model.Critere critere =
                demandeAchatCritereService.creerOuRecupererCritere(libelle);
        return ResponseEntity.ok(Map.of(
                "id", critere.getId(),
                "libelle", critere.getLibelle()));
    }

    @DeleteMapping("/api/criteres-demandes/{id}")
    @org.springframework.web.bind.annotation.ResponseBody
    public ResponseEntity<Void> supprimerCritereAjax(@PathVariable Integer id) {
        demandeAchatCritereService.supprimerCritere(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/criteres")
    @org.springframework.web.bind.annotation.ResponseBody
    public ResponseEntity<List<Map<String, Object>>> listerCriteresAjax() {
        List<Map<String, Object>> criteres =
                demandeAchatCritereService.findAllCriteres().stream()
                        .map(critere -> Map.<String, Object>of(
                                "id", critere.getId(),
                                "libelle", critere.getLibelle()))
                        .toList();
        return ResponseEntity.ok(criteres);
    }

    @PostMapping("/criteres")
    public String creerCritere(@RequestParam Integer demandeId,
                               @RequestParam String libelle,
                               entreprise.si.model.Critere critere) {
        critere.setLibelle(libelle);
        demandeAchatCritereService.saveCritere(critere);
        return "redirect:/demandes-achat/" + demandeId;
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

    @PostMapping("/{id}/satisfaire-stock")
    public String satisfaireDepuisStock(@PathVariable Integer id,
                                        @RequestParam(required = false) Integer utilisateurId) {
        satisfactionStockService.satisfaireDepuisStock(id, utilisateurId);
        return "redirect:/demandes-achat/" + id;
    }

    @PostMapping("/{id}/livraison")
    public String enregistrerLivraison(@PathVariable Integer id,
                                       @RequestParam(required = false) Integer utilisateurId,
                                       @RequestParam List<Integer> produitIds,
                                       @RequestParam List<Integer> quantitesLivrees) {
        if (produitIds.size() != quantitesLivrees.size()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Les listes de produits et de quantités doivent avoir la même taille.");
        }

        Map<Integer, Integer> quantites = new HashMap<>();
        for (int i = 0; i < produitIds.size(); i++) {
            Integer produitId = produitIds.get(i);
            Integer quantite = quantitesLivrees.get(i);
            if (quantite != null) {
                quantites.put(produitId, quantite);
            }
        }

        livraisonService.enregistrerLivraison(id, quantites, utilisateurId);
        return "redirect:/demandes-achat/" + id;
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
        model.addAttribute("criteres", demandeAchatCritereService.findAllCriteres());
    }
}
