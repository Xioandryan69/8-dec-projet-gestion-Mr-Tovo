package entreprise.si.controller;

import entreprise.si.model.DemandeAchat;
import entreprise.si.model.Departement;
import entreprise.si.model.LigneDemande;
import entreprise.si.model.Produit;
import entreprise.si.model.Utilisateur;
import entreprise.si.repository.StockRepository;
import entreprise.si.service.DemandeAchatService;
import entreprise.si.service.DemandeAchatCritereService;
import entreprise.si.service.DepartementService;
import entreprise.si.service.ProduitService;
import entreprise.si.service.UtilisateurService;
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
@RequestMapping("/demandes-achat")
public class DemandeAchatController {

    private final DemandeAchatService demandeAchatService;
    private final DepartementService departementService;
    private final UtilisateurService utilisateurService;
    private final ProduitService produitService;
    private final StockRepository stockRepository;
    private final DemandeAchatCritereService demandeAchatCritereService;

    public DemandeAchatController(DemandeAchatService demandeAchatService,
                                  DepartementService departementService,
                                  UtilisateurService utilisateurService,
                                  ProduitService produitService,
                                  StockRepository stockRepository,
                                  DemandeAchatCritereService demandeAchatCritereService) {
        this.demandeAchatService = demandeAchatService;
        this.departementService = departementService;
        this.utilisateurService = utilisateurService;
        this.produitService = produitService;
        this.stockRepository = stockRepository;
        this.demandeAchatCritereService = demandeAchatCritereService;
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
        model.addAttribute("demande", findDemande(id));
        model.addAttribute("produits", produitService.findAll());
        model.addAttribute("criteres", demandeAchatCritereService.findAllCriteres());
        return "demandes-achat/detail";
    }

    @PostMapping
    public String save(@RequestParam Integer departementId,
                       @RequestParam Integer utilisateurId,
                       @RequestParam String motif,
                       @RequestParam(required = false) Integer produitId,
                       @RequestParam(required = false) Integer quantite) {
        DemandeAchat demande = new DemandeAchat();
        demande.setDepartement(findDepartement(departementId));
        demande.setUtilisateur(findUtilisateur(utilisateurId));
        demande.setMotif(motif);
        demande = demandeAchatService.save(demande);

        if (produitId != null && quantite != null) {
            LigneDemande ligne = new LigneDemande();
            ligne.setProduit(findProduit(produitId));
            ligne.setQuantite(quantite);
            demandeAchatService.ajouterLigne(demande, ligne);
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
    }
}
