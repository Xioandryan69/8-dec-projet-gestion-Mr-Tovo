package entreprise.si.controller;

import entreprise.si.model.Statut;
import entreprise.si.service.StatutService;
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
@RequestMapping("/statuts")
public class StatutController {

    private final StatutService statutService;

    public StatutController(StatutService statutService) {
        this.statutService = statutService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("statuts", statutService.findAll());
        return "statuts/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("statut", new Statut());
        return "statuts/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Integer id, Model model) {
        model.addAttribute("statut", findStatut(id));
        return "statuts/form";
    }

    @PostMapping
    public String save(@ModelAttribute Statut statut) {
        statutService.save(statut);
        return "redirect:/statuts";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Integer id, @ModelAttribute Statut statut) {
        Statut existing = findStatut(id);
        BeanUtils.copyProperties(statut, existing, "id");
        statutService.save(existing);
        return "redirect:/statuts";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Integer id) {
        statutService.deleteById(id);
        return "redirect:/statuts";
    }

    private Statut findStatut(Integer id) {
        return statutService.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Statut introuvable : " + id));
    }
}