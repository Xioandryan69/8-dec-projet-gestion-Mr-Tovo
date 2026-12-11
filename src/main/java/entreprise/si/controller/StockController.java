package entreprise.si.controller;

import entreprise.si.model.Stock;
import entreprise.si.service.DepartementService;
import entreprise.si.service.ProduitService;
import entreprise.si.service.StockService;
import entreprise.si.service.UtilisateurService;
import org.springframework.beans.BeanUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;

@Controller
@RequestMapping("/stocks")
public class StockController {

    private final StockService stockService;
    private final ProduitService produitService;
    private final DepartementService departementService;
    private final UtilisateurService utilisateurService;

    public StockController(StockService stockService,
                           ProduitService produitService,
                           DepartementService departementService,
                           UtilisateurService utilisateurService) {
        this.stockService = stockService;
        this.produitService = produitService;
        this.departementService = departementService;
        this.utilisateurService = utilisateurService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("stocks", stockService.findAll());
        model.addAttribute("utilisateurs", utilisateurService.findAll());
        return "stocks/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("stock", new Stock());
        addFormData(model);
        return "stocks/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Integer id, Model model) {
        model.addAttribute("stock", findStock(id));
        addFormData(model);
        return "stocks/form";
    }

    @PostMapping
    public String save(@ModelAttribute Stock stock) {
        stockService.save(stock);
        return "redirect:/stocks";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Integer id, @ModelAttribute Stock stock) {
        Stock existing = findStock(id);
        BeanUtils.copyProperties(stock, existing, "id", "derniereMiseAJour");
        stockService.save(existing);
        return "redirect:/stocks";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Integer id) {
        stockService.deleteById(id);
        return "redirect:/stocks";
    }

    private Stock findStock(Integer id) {
        return stockService.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Stock introuvable : " + id));
    }

    private void addFormData(Model model) {
        model.addAttribute("produits", produitService.findAll());
        model.addAttribute("departements", departementService.findAll());
    }
}
