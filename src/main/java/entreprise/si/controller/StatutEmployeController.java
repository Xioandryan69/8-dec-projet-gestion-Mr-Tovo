package entreprise.si.controller;

import entreprise.si.model.StatutEmploye;
import entreprise.si.service.StatutEmployeService;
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
@RequestMapping("/statuts-employes")
public class StatutEmployeController {

    private final StatutEmployeService statutEmployeService;

    public StatutEmployeController(StatutEmployeService statutEmployeService) {
        this.statutEmployeService = statutEmployeService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("statutsEmployes", statutEmployeService.findAll());
        return "statuts-employes/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("statutEmploye", new StatutEmploye());
        return "statuts-employes/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Integer id, Model model) {
        model.addAttribute("statutEmploye", findStatutEmploye(id));
        return "statuts-employes/form";
    }

    @PostMapping
    public String save(@ModelAttribute StatutEmploye statutEmploye) {
        statutEmployeService.save(statutEmploye);
        return "redirect:/statuts-employes";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Integer id, @ModelAttribute StatutEmploye statutEmploye) {
        StatutEmploye existing = findStatutEmploye(id);
        BeanUtils.copyProperties(statutEmploye, existing, "id");
        statutEmployeService.save(existing);
        return "redirect:/statuts-employes";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Integer id) {
        statutEmployeService.deleteById(id);
        return "redirect:/statuts-employes";
    }

    private StatutEmploye findStatutEmploye(Integer id) {
        return statutEmployeService.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Statut employé introuvable : " + id));
    }
}
