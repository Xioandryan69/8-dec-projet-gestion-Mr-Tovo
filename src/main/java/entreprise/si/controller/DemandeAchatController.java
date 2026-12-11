package entreprise.si.controller;

import entreprise.si.model.DemandeAchat;
import entreprise.si.model.DemandeAchatCritere;
import entreprise.si.model.Departement;
import entreprise.si.model.LigneDemande;
import entreprise.si.model.Produit;
import entreprise.si.model.Stock;
import entreprise.si.model.Utilisateur;
import entreprise.si.security.AuthInterceptor;
import entreprise.si.repository.StockRepository;
import entreprise.si.service.DemandeAchatService;
import entreprise.si.service.DemandeAchatCritereService;
import entreprise.si.service.FournisseurReponseExcelService;
import entreprise.si.service.LivraisonService;
import entreprise.si.service.SatisfactionStockService;
import entreprise.si.service.DepartementService;
import entreprise.si.service.ProduitService;
import jakarta.servlet.http.HttpSession;
import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpStatus;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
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
    private final ProduitService produitService;
    private final StockRepository stockRepository;
    private final DemandeAchatCritereService demandeAchatCritereService;
    private final LivraisonService livraisonService;
    private final SatisfactionStockService satisfactionStockService;
    private final FournisseurReponseExcelService fournisseurReponseExcelService;

    public DemandeAchatController(DemandeAchatService demandeAchatService,
            DepartementService departementService,
            ProduitService produitService,
            StockRepository stockRepository,
            DemandeAchatCritereService demandeAchatCritereService,
            LivraisonService livraisonService,
            SatisfactionStockService satisfactionStockService,
            FournisseurReponseExcelService fournisseurReponseExcelService) {
        this.demandeAchatService = demandeAchatService;
        this.departementService = departementService;
        this.produitService = produitService;
        this.stockRepository = stockRepository;
        this.demandeAchatCritereService = demandeAchatCritereService;
        this.livraisonService = livraisonService;
        this.satisfactionStockService = satisfactionStockService;
        this.fournisseurReponseExcelService = fournisseurReponseExcelService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("demandes", demandeAchatService.findAll());
        model.addAttribute("stocksAlerte", stockRepository.findStocksEnAlerte());
        return "demandes-achat/list";
    }

    @GetMapping("/new")
    public String createForm(@RequestParam(required = false) Integer stockId, Model model) {
        DemandeAchat demande = new DemandeAchat();
        Integer prefillProduitId = null;
        Integer prefillQuantite = null;
        if (stockId != null) {
            Stock stock = stockRepository.findById(stockId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Stock introuvable : " + stockId));
            if (stock.getQuantite() == null || stock.getStockMinimum() == null
                    || stock.getQuantite() > stock.getStockMinimum()) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "Ce stock ne déclenche plus d'alerte.");
            }
            demande.setDepartement(stock.getDepartement());
            demande.setMotif("Réapprovisionnement suite à une alerte de stock.");
            prefillProduitId = stock.getProduit().getId();
            prefillQuantite = Math.max(1, stock.getStockMinimum() - stock.getQuantite());
        }
        model.addAttribute("demande", demande);
        model.addAttribute("prefillProduitId", prefillProduitId);
        model.addAttribute("prefillQuantite", prefillQuantite);
        addFormData(model);
        return "demandes-achat/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Integer id, Model model, HttpSession session) {
        DemandeAchat demande = findDemande(id);
        verifierProprietaireBrouillon(demande, utilisateurConnecte(session));
        model.addAttribute("demande", demande);
        addFormData(model);
        return "demandes-achat/form";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Integer id, Model model, HttpSession session) {
        DemandeAchat demande = findDemande(id);
        for (LigneDemande ligne : demande.getLignes()) {
            ligne.setCriteres(new ArrayList<>(
                    demandeAchatCritereService.findCriteresLigne(ligne.getId())));
        }
        Object utilisateurSession = session.getAttribute(AuthInterceptor.SESSION_USER_ATTRIBUTE);
        Utilisateur utilisateur = utilisateurSession instanceof Utilisateur currentUser ? currentUser : null;
        model.addAttribute("demande", demande);
        model.addAttribute("produits", produitService.findAll());
        model.addAttribute("criteres", demandeAchatCritereService.findAllCriteres());
        model.addAttribute("peutValider", estGestionnaireOuAdmin(utilisateur));
        model.addAttribute("peutAnnuler", utilisateur != null
                && ("BROUILLON".equals(demande.getStatut())
                && (estGestionnaireOuAdmin(utilisateur)
                || demande.getUtilisateur().getId().equals(utilisateur.getId()))));
        return "demandes-achat/detail";
    }

    @GetMapping("/{id}/exporter-excel")
    public ResponseEntity<byte[]> exporterExcel(@PathVariable Integer id) {
        DemandeAchat demande = findDemande(id);
        List<DemandeAchatCritere> criteres = demande.getLignes().stream()
                .flatMap(ligne -> demandeAchatCritereService.findCriteresLigne(ligne.getId()).stream())
                .toList();
        byte[] fichier = fournisseurReponseExcelService.generer(
                demande.getId(), demande.getMotif(), demande.getLignes(), criteres);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename("demande-achat-" + id + ".xlsx", StandardCharsets.UTF_8)
                .build());
        return new ResponseEntity<>(fichier, headers, HttpStatus.OK);
    }

    @PostMapping
    public String save(@RequestParam Integer departementId,
            @RequestParam String motif,
            @RequestParam(required = false) List<Integer> produitIds,
            @RequestParam(required = false) List<Integer> quantites,
            @RequestParam(required = false) List<Integer> critereLigneIndexes,
            @RequestParam(required = false) List<String> critereLibelles,
            @RequestParam(required = false) List<String> critereValeurs,
            HttpSession session) {
        int nombreLignes = produitIds == null ? 0 : produitIds.size();
        if (nombreLignes == 0 || quantites == null || quantites.size() != nombreLignes) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Ajoutez au moins un produit avec une quantité valide.");
        }
        if ((critereLigneIndexes == null ? 0 : critereLigneIndexes.size())
                != (critereLibelles == null ? 0 : critereLibelles.size())
                || (critereLigneIndexes == null ? 0 : critereLigneIndexes.size())
                != (critereValeurs == null ? 0 : critereValeurs.size())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Les critères des produits sont incomplets.");
        }
        if (new java.util.HashSet<>(produitIds).size() != nombreLignes) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Un même produit ne peut apparaître qu'une seule fois.");
        }
        for (int i = 0; i < nombreLignes; i++) {
            if (produitIds.get(i) == null || quantites.get(i) == null || quantites.get(i) <= 0) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Chaque produit doit avoir une quantité supérieure à zéro.");
            }
        }
        if (critereLigneIndexes != null) {
            for (Integer index : critereLigneIndexes) {
                if (index == null || index < 0 || index >= nombreLignes) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST, "Un critère est associé à un produit invalide.");
                }
            }
            for (int i = 0; i < critereLigneIndexes.size(); i++) {
                if (critereLibelles.get(i) == null || critereValeurs.get(i) == null) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST, "Chaque critère doit avoir un nom et une valeur.");
                }
            }
        }

        List<Produit> produitsDemandes = produitIds.stream().map(this::findProduit).toList();
        DemandeAchat demande = new DemandeAchat();
        demande.setDepartement(findDepartement(departementId));
        demande.setUtilisateur(utilisateurConnecte(session));
        demande.setMotif(motif);
        demande = demandeAchatService.save(demande);

        List<LigneDemande> lignesEnregistrees = new ArrayList<>();
        for (int i = 0; i < nombreLignes; i++) {
            LigneDemande ligne = new LigneDemande();
            ligne.setProduit(produitsDemandes.get(i));
            ligne.setQuantite(quantites.get(i));
            demande = demandeAchatService.ajouterLigne(demande, ligne);
            Integer produitId = produitsDemandes.get(i).getId();
            lignesEnregistrees.add(demande.getLignes().stream()
                    .filter(item -> item.getProduit().getId().equals(produitId))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException(
                            "Impossible de récupérer la ligne ajoutée.")));
        }

        if (critereLigneIndexes != null) {
            for (int i = 0; i < critereLigneIndexes.size(); i++) {
                String libelle = critereLibelles.get(i).trim();
                String valeur = critereValeurs.get(i).trim();
                if (!libelle.isBlank() && !valeur.isBlank()) {
                    entreprise.si.model.Critere critere = demandeAchatCritereService
                            .creerOuRecupererCritere(libelle);
                    demandeAchatCritereService.ajouterCritere(
                            lignesEnregistrees.get(critereLigneIndexes.get(i)).getId(),
                            critere.getId(), valeur);
                }
            }
        }
        return "redirect:/demandes-achat/" + demande.getId();
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Integer id,
            @RequestParam Integer departementId,
            @RequestParam String motif,
            HttpSession session) {
        DemandeAchat demande = findDemande(id);
        verifierProprietaireBrouillon(demande, utilisateurConnecte(session));
        demande.setDepartement(findDepartement(departementId));
        demande.setMotif(motif);
        demandeAchatService.save(demande);
        return "redirect:/demandes-achat/" + id;
    }

    @PostMapping("/{id}/lignes")
    public String ajouterLigne(@PathVariable Integer id,
            @RequestParam Integer produitId,
            @RequestParam Integer quantite,
            HttpSession session) {
        DemandeAchat demande = findDemande(id);
        verifierProprietaireBrouillon(demande, utilisateurConnecte(session));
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
        entreprise.si.model.DemandeAchatCritere lien = demandeAchatCritereService.ajouterCritere(ligneId, critereId,
                valeur);
        return ResponseEntity.ok(Map.of(
                "id", lien.getId(),
                "libelle", lien.getCritere().getLibelle(),
                "valeur", lien.getValeur()));
    }

    @org.springframework.web.bind.annotation.PutMapping("/api/criteres-demandes/{id}")
    @org.springframework.web.bind.annotation.ResponseBody
    public ResponseEntity<Map<String, Object>> modifierCritereAjax(
            @PathVariable Integer id,
            @RequestParam String valeur) {
        entreprise.si.model.DemandeAchatCritere lien =
                demandeAchatCritereService.modifierValeur(id, valeur);
        return ResponseEntity.ok(Map.of("id", lien.getId(), "valeur", lien.getValeur()));
    }

    @PostMapping("/api/criteres")
    @org.springframework.web.bind.annotation.ResponseBody
    public ResponseEntity<Map<String, Object>> creerCritereAjax(
            @RequestParam String libelle) {
        entreprise.si.model.Critere critere = demandeAchatCritereService.creerOuRecupererCritere(libelle);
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
        List<Map<String, Object>> criteres = demandeAchatCritereService.findAllCriteres().stream()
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

    @PostMapping("/{id}/valider-gestionnaire")
    public String validerParGestionnaire(@PathVariable Integer id, HttpSession session) {
        demandeAchatService.validerParGestionnaire(
                id, utilisateurConnecte(session).getId());
        return "redirect:/demandes-achat/" + id;
    }

    @PostMapping("/{id}/annuler")
    public String annuler(@PathVariable Integer id, HttpSession session) {
        demandeAchatService.annuler(id, utilisateurConnecte(session).getId());
        return "redirect:/demandes-achat/" + id;
    }

    @PostMapping("/depuis-stock/{stockId}")
    public String ouvrirFormulaireDepuisStock(@PathVariable Integer stockId) {
        return "redirect:/demandes-achat/new?stockId=" + stockId;
    }

    @PostMapping("/{id}/satisfaire-stock")
    public String satisfaireDepuisStock(@PathVariable Integer id,
            HttpSession session) {
        satisfactionStockService.satisfaireDepuisStock(id, utilisateurConnecte(session).getId());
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
    public String delete(@PathVariable Integer id, HttpSession session) {
        DemandeAchat demande = findDemande(id);
        verifierProprietaireBrouillon(demande, utilisateurConnecte(session));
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

    private Utilisateur utilisateurConnecte(HttpSession session) {
        Object utilisateur = session.getAttribute(AuthInterceptor.SESSION_USER_ATTRIBUTE);
        if (utilisateur instanceof Utilisateur currentUser) {
            return currentUser;
        }
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Connexion requise.");
    }

    private boolean estGestionnaireOuAdmin(Utilisateur utilisateur) {
        if (utilisateur == null || utilisateur.getRole() == null
                || utilisateur.getRole().getLibelle() == null) {
            return false;
        }
        return java.util.Set.of("GESTIONNAIRE", "ADMIN", "ADMINISTRATEUR")
                .contains(utilisateur.getRole().getLibelle().trim().toUpperCase(java.util.Locale.ROOT));
    }

    private void verifierProprietaireBrouillon(DemandeAchat demande, Utilisateur utilisateur) {
        if (!demande.getUtilisateur().getId().equals(utilisateur.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Seul le demandeur peut modifier cette demande.");
        }
        if (!"BROUILLON".equals(demande.getStatut())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Seule une demande brouillon peut être modifiée.");
        }
    }

    private Produit findProduit(Integer id) {
        return produitService.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Produit introuvable : " + id));
    }

    private void addFormData(Model model) {
        model.addAttribute("departements", departementService.findAll());
        model.addAttribute("produits", produitService.findAll());
        model.addAttribute("criteres", demandeAchatCritereService.findAllCriteres());
    }

}
