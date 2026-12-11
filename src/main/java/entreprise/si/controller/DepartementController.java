package entreprise.si.controller;

import entreprise.si.model.Departement;
import entreprise.si.model.Utilisateur;
import entreprise.si.service.DepartementService;
import entreprise.si.service.EmployeService;
import entreprise.si.service.VilleService;
import entreprise.si.security.AuthInterceptor;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;
import java.util.Locale;
import java.util.Set;

@Controller
@RequestMapping("/departements")
public class DepartementController {

    private final DepartementService departementService;
    private final EmployeService employeService;
    private final VilleService villeService;

    public DepartementController(DepartementService departementService,
                                 EmployeService employeService,
                                 VilleService villeService) {
        this.departementService = departementService;
        this.employeService = employeService;
        this.villeService = villeService;
    }

    @GetMapping
    public String list(HttpSession session, Model model) {
        requireAdmin(session);
        model.addAttribute("departements", departementService.findAll());
        return "departements/list";
    }

    @GetMapping("/new")
    public String createForm(HttpSession session, Model model) {
        requireAdmin(session);
        model.addAttribute("departement", new Departement());
        addFormData(model);
        return "departements/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Integer id, HttpSession session, Model model) {
        requireAdmin(session);
        model.addAttribute("departement", findDepartement(id));
        addFormData(model);
        return "departements/form";
    }

    @PostMapping
    public String save(@ModelAttribute Departement departement, HttpSession session) {
        requireAdmin(session);
        validate(departement);
        if (departementService.existsByCodeIgnoreCase(departement.getCode().trim())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce code département existe déjà.");
        }
        applyRelations(departement);
        departementService.save(departement);
        return "redirect:/departements";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Integer id,
                         @ModelAttribute Departement departement,
                         HttpSession session) {
        requireAdmin(session);
        Departement existing = findDepartement(id);
        validate(departement);
        if (departementService.existsByCodeIgnoreCaseAndIdNot(departement.getCode().trim(), id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce code département existe déjà.");
        }
        existing.setCode(departement.getCode().trim());
        existing.setLibelle(departement.getLibelle().trim());
        existing.setActif(Boolean.TRUE.equals(departement.getActif()));
        existing.setVille(departement.getVille() == null || departement.getVille().getId() == null
                ? null
                : villeService.findById(departement.getVille().getId())
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.BAD_REQUEST, "Ville invalide.")));
        existing.setManager(departement.getManager() == null || departement.getManager().getId() == null
                ? null
                : employeService.findById(departement.getManager().getId())
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.BAD_REQUEST, "Manager invalide.")));
        departementService.save(existing);
        return "redirect:/departements";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Integer id, HttpSession session) {
        requireAdmin(session);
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
        model.addAttribute("villes", villeService.findAll());
    }

    private void applyRelations(Departement departement) {
        if (departement.getVille() != null && departement.getVille().getId() != null) {
            departement.setVille(villeService.findById(departement.getVille().getId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ville invalide.")));
        } else {
            departement.setVille(null);
        }
        if (departement.getManager() != null && departement.getManager().getId() != null) {
            departement.setManager(employeService.findById(departement.getManager().getId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.BAD_REQUEST, "Manager invalide.")));
        } else {
            departement.setManager(null);
        }
    }

    private void validate(Departement departement) {
        if (departement.getCode() == null || departement.getCode().isBlank()
                || departement.getCode().trim().length() > 50) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Le code est obligatoire (50 caractères maximum).");
        }
        if (departement.getLibelle() == null || departement.getLibelle().isBlank()
                || departement.getLibelle().trim().length() > 150) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Le libellé est obligatoire (150 caractères maximum).");
        }
    }

    private Utilisateur requireAdmin(HttpSession session) {
        Object value = session.getAttribute(AuthInterceptor.SESSION_USER_ATTRIBUTE);
        if (!(value instanceof Utilisateur utilisateur)
                || utilisateur.getRole() == null
                || !Set.of("ADMIN", "ADMINISTRATEUR").contains(
                        utilisateur.getRole().getLibelle().trim().toUpperCase(Locale.ROOT))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Accès réservé à l'administration.");
        }
        return utilisateur;
    }
}
