package entreprise.si.controller;

import entreprise.si.model.Employe;
import entreprise.si.service.EmployeService;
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
@RequestMapping("/employes")
public class EmployeController {

    private final EmployeService employeService;
    private final UtilisateurService utilisateurService;

    public EmployeController(EmployeService employeService, UtilisateurService utilisateurService) {
        this.employeService = employeService;
        this.utilisateurService = utilisateurService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("employes", employeService.findAll());
        return "employes/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("employe", new Employe());
        addFormData(model);
        return "employes/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Integer id, Model model) {
        model.addAttribute("employe", findEmploye(id));
        addFormData(model);
        return "employes/form";
    }

    @PostMapping
    public String save(@ModelAttribute Employe employe) {
        employeService.save(employe);
        return "redirect:/employes";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Integer id, @ModelAttribute Employe employe) {
        Employe existing = findEmploye(id);
        BeanUtils.copyProperties(employe, existing, "id");
        employeService.save(existing);
        return "redirect:/employes";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Integer id) {
        employeService.deleteById(id);
        return "redirect:/employes";
    }

    private Employe findEmploye(Integer id) {
        return employeService.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Employé introuvable : " + id));
    }

    private void addFormData(Model model) {
        model.addAttribute("utilisateurs", utilisateurService.findAll());
    }
}
