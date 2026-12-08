package entreprise.si.controller;

import entreprise.si.model.Historique;
import entreprise.si.service.DepartementService;
import entreprise.si.service.HistoriqueEmploye;
import entreprise.si.service.MouvementService;
import entreprise.si.service.ProduitService;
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
@RequestMapping("/historiques")
public class HistoriqueController {

    private final HistoriqueEmploye historiqueService;
    private final MouvementService mouvementService;
    private final ProduitService produitService;
    private final DepartementService departementService;
    private final UtilisateurService utilisateurService;

    public HistoriqueController(HistoriqueEmploye historiqueService,
                                MouvementService mouvementService,
                                ProduitService produitService,
                                DepartementService departementService,
                                UtilisateurService utilisateurService) {
        this.historiqueService = historiqueService;
        this.mouvementService = mouvementService;
        this.produitService = produitService;
        this.departementService = departementService;
        this.utilisateurService = utilisateurService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("historiques", historiqueService.findAll());
        return "historiques/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("historique", new Historique());
        addFormData(model);
        return "historiques/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Integer id, Model model) {
        model.addAttribute("historique", findHistorique(id));
        addFormData(model);
        return "historiques/form";
    }

    @PostMapping
    public String save(@ModelAttribute Historique historique) {
        historiqueService.save(historique);
        return "redirect:/historiques";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Integer id, @ModelAttribute Historique historique) {
        Historique existing = findHistorique(id);
        BeanUtils.copyProperties(historique, existing, "id", "dateHistorique");
        historiqueService.save(existing);
        return "redirect:/historiques";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Integer id) {
        historiqueService.deleteById(id);
        return "redirect:/historiques";
    }

    private Historique findHistorique(Integer id) {
        return historiqueService.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Historique introuvable : " + id));
    }

    private void addFormData(Model model) {
        model.addAttribute("mouvements", mouvementService.findAll());
        model.addAttribute("produits", produitService.findAll());
        model.addAttribute("departements", departementService.findAll());
        model.addAttribute("utilisateurs", utilisateurService.findAll());
    }
}
