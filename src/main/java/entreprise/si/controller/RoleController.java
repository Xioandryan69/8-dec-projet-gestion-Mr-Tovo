package entreprise.si.controller;

import entreprise.si.model.Role;
import entreprise.si.service.RoleService;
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
@RequestMapping("/roles")
public class RoleController {

    private final RoleService roleService;

    public RoleController(RoleService roleService) {
        this.roleService = roleService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("roles", roleService.findAll());
        return "roles/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("role", new Role());
        return "roles/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Integer id, Model model) {
        model.addAttribute("role", findRole(id));
        return "roles/form";
    }

    @PostMapping
    public String save(@ModelAttribute Role role) {
        roleService.save(role);
        return "redirect:/roles";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Integer id, @ModelAttribute Role role) {
        Role existing = findRole(id);
        BeanUtils.copyProperties(role, existing, "id");
        roleService.save(existing);
        return "redirect:/roles";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Integer id) {
        roleService.deleteById(id);
        return "redirect:/roles";
    }

    private Role findRole(Integer id) {
        return roleService.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Rôle introuvable : " + id));
    }
}
