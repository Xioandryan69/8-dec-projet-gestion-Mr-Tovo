package entreprise.si.controller;

import entreprise.si.model.Departement;
import entreprise.si.service.DepartementService;
import entreprise.si.service.EmployeService;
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
@RequestMapping("/departements")
public class DepartementController {

    private final DepartementService departementService;
    private final EmployeService employeService;

    public DepartementController(DepartementService departementService, EmployeService employeService) {
        this.departementService = departementService;
        this.employeService = employeService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("departements", departementService.findAll());
        return "departements/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("departement", new Departement());
        addFormData(model);
        return "departements/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Integer id, Model model) {
        model.addAttribute("departement", findDepartement(id));
        addFormData(model);
        return "departements/form";
    }

    @PostMapping
    public String save(@ModelAttribute Departement departement) {
        departementService.save(departement);
        return "redirect:/departements";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Integer id, @ModelAttribute Departement departement) {
        Departement existing = findDepartement(id);
        BeanUtils.copyProperties(departement, existing, "id");
        departementService.save(existing);
        return "redirect:/departements";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Integer id) {
        departementService.deleteById(id);
        return "redirect:/departements";
    }

    private Departement findDepartement(Integer id) {
        return departementService.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Département introuvable : " + id));
    }

    private void addFormData(Model model) {
        model.addAttribute("employes", employeService.findAll());
    }
}
