package entreprise.si.controller;

import entreprise.si.model.Departement;
import entreprise.si.model.DetailInventaire;
import entreprise.si.model.Inventaire;
import entreprise.si.model.Produit;
import entreprise.si.model.Stock;
import entreprise.si.service.DepartementService;
import entreprise.si.service.DetailInventaireService;
import entreprise.si.service.InventaireService;
import entreprise.si.service.ProduitService;
import entreprise.si.service.StockService;
import entreprise.si.service.UtilisateurService;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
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
@RequestMapping("/inventaires")
public class InventaireController {

    private final InventaireService inventaireService;
    private final DepartementService departementService;
    private final UtilisateurService utilisateurService;
    private final DetailInventaireService detailInventaireService;
    private final ProduitService produitService;
    private final StockService stockService;

    public InventaireController(InventaireService inventaireService,
                                DepartementService departementService,
                                UtilisateurService utilisateurService,
                                DetailInventaireService detailInventaireService,
                                ProduitService produitService,
                                StockService stockService) {
        this.inventaireService = inventaireService;
        this.departementService = departementService;
        this.utilisateurService = utilisateurService;
        this.detailInventaireService = detailInventaireService;
        this.produitService = produitService;
        this.stockService = stockService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("inventaires", inventaireService.findAll());
        model.addAttribute("departements", departementService.findAll());
        return "inventaires/list";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Integer id, Model model) {
        Inventaire inventaire = findInventaire(id);
        model.addAttribute("inventaire", inventaire);
        List<Map<String, Object>> details = detailInventaireService.findByInventaireId(id).stream()
                .map(this::detailPourVue)
                .toList();
        model.addAttribute("details", details);
        model.addAttribute("totalPhysique", details.stream()
                .mapToInt(detail -> (Integer) detail.get("quantitePhysique"))
                .sum());
        return "inventaires/detail";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("inventaire", new Inventaire());
        model.addAttribute("details", new ArrayList<DetailInventaire>());
        addFormData(model, null);
        return "inventaires/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Integer id, Model model) {
        Inventaire inventaire = findInventaire(id);
        Integer departementId = inventaire.getDepartement() == null ? null : inventaire.getDepartement().getId();
        model.addAttribute("inventaire", inventaire);
        model.addAttribute("details", detailInventaireService.findByInventaireId(id).stream()
                .map(this::detailPourVue)
                .toList());
        addFormData(model, departementId);
        return "inventaires/modif";
    }

    @PostMapping
    public String save(@ModelAttribute Inventaire inventaire,
                       @RequestParam(value = "produitIds", required = false) List<Integer> produitIds,
                       @RequestParam(value = "quantitesPhysiques", required = false) List<Integer> quantitesPhysiques) {
        saveInventaire(inventaire, produitIds, quantitesPhysiques);
        return "redirect:/inventaires";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Integer id,
                         @ModelAttribute Inventaire inventaire,
                         @RequestParam(value = "produitIds", required = false) List<Integer> produitIds,
                         @RequestParam(value = "quantitesPhysiques", required = false) List<Integer> quantitesPhysiques) {
        Inventaire existing = findInventaire(id);
        BeanUtils.copyProperties(inventaire, existing, "id", "dateInventaire", "utilisateur");
        detailInventaireService.findByInventaireId(id)
                .forEach(detail -> detailInventaireService.deleteById(detail.getId()));
        saveInventaire(existing, produitIds, quantitesPhysiques);
        return "redirect:/inventaires";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Integer id) {
        inventaireService.deleteById(id);
        return "redirect:/inventaires";
    }

    private Inventaire findInventaire(Integer id) {
        return inventaireService.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Inventaire introuvable : " + id));
    }

    private Map<String, Object> detailPourVue(DetailInventaire detail) {
        return Map.of(
                "produitId", detail.getProduit().getId(),
                "produitLibelle", detail.getProduit().getLibelle(),
                "quantiteTheorique", detail.getQuantiteTheorique(),
                "quantitePhysique", detail.getQuantitePhysique(),
                "ecart", detail.getEcart() == null
                        ? detail.getQuantitePhysique() - detail.getQuantiteTheorique()
                        : detail.getEcart());
    }

    private void saveInventaire(Inventaire inventaire, List<Integer> produitIds, List<Integer> quantitesPhysiques) {
        if (inventaire.getDepartement() == null || inventaire.getDepartement().getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Département obligatoire");
        }

        Departement departement = departementService.findById(inventaire.getDepartement().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Département introuvable"));
        inventaire.setDepartement(departement);

        if (inventaire.getStatut() == null || inventaire.getStatut().isBlank()) {
            inventaire.setStatut("EN_COURS");
        }

        Inventaire saved = inventaireService.save(inventaire);
        if (produitIds == null || quantitesPhysiques == null) {
            return;
        }

        Map<Integer, Stock> stocksParProduit = stockService.findByDepartementId(departement.getId()).stream()
                .filter(stock -> stock.getProduit() != null && stock.getProduit().getId() != null)
                .collect(Collectors.toMap(
                        stock -> stock.getProduit().getId(),
                        stock -> stock,
                        (first, second) -> first));

        int count = Math.min(produitIds.size(), quantitesPhysiques.size());
        for (int index = 0; index < count; index++) {
            Integer produitId = produitIds.get(index);
            Integer physique = quantitesPhysiques.get(index);
            if (produitId == null || physique == null) {
                continue;
            }

            Produit produit = produitService.findById(produitId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Produit introuvable"));

            Stock stock = stocksParProduit.get(produitId);
            DetailInventaire detail = new DetailInventaire();
            detail.setInventaire(saved);
            detail.setProduit(produit);
            detail.setQuantiteTheorique(stock == null || stock.getQuantite() == null ? 0 : stock.getQuantite());
            detail.setQuantitePhysique(physique);
            detailInventaireService.save(detail);
        }
    }

    private void addFormData(Model model, Integer departementId) {
        model.addAttribute("departements", departementService.findAll());
        model.addAttribute("utilisateurs", utilisateurService.findAll());
        model.addAttribute("selectedDepartementId", departementId);
        model.addAttribute("produitsParDepartement", stockService.findAll().stream()
                .filter(stock -> stock.getProduit() != null
                        && stock.getDepartement() != null
                        && stock.getDepartement().getId() != null
                        && Objects.nonNull(stock.getProduit().getId()))
                .collect(Collectors.groupingBy(
                        stock -> stock.getDepartement().getId(),
                        LinkedHashMap::new,
                        Collectors.mapping(stock -> Map.<String, Object>of(
                                "id", stock.getProduit().getId(),
                                "libelle", stock.getProduit().getLibelle(),
                                "quantite", stock.getQuantite() == null ? 0 : stock.getQuantite()),
                                Collectors.toList()))));
    }
}