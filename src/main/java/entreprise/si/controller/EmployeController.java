package entreprise.si.controller;

import entreprise.si.model.Employe;
import entreprise.si.model.Utilisateur;
import entreprise.si.service.EmployeService;
import entreprise.si.service.StatutEmployeService;
import entreprise.si.service.UtilisateurService;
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
import org.springframework.util.StringUtils;
import java.util.Locale;
import java.util.Set;
import org.springframework.web.server.ResponseStatusException;

@Controller
@RequestMapping("/employes")
public class EmployeController {

    private final EmployeService employeService;
    private final UtilisateurService utilisateurService;
    private final StatutEmployeService statutEmployeService;

    public EmployeController(EmployeService employeService,
                             UtilisateurService utilisateurService,
                             StatutEmployeService statutEmployeService) {
        this.employeService = employeService;
        this.utilisateurService = utilisateurService;
        this.statutEmployeService = statutEmployeService;
    }

    @GetMapping
    public String list(HttpSession session, Model model) {
        requireAdmin(session);
        model.addAttribute("employes", employeService.findAll());
        model.addAttribute("statutsEmployes", statutEmployeService.findAll().stream()
                .collect(java.util.stream.Collectors.toMap(
                        statut -> statut.getId(), statut -> statut.getLibelle())));
        return "employes/list";
    }

    @GetMapping("/new")
    public String createForm(HttpSession session, Model model) {
        requireAdmin(session);
        Employe employe = new Employe();
        employe.setStatutId(statutEmployeService.findAll().stream()
                .map(statut -> statut.getId())
                .findFirst()
                .orElse(null));
        model.addAttribute("employe", employe);
        addFormData(model);
        return "employes/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Integer id, HttpSession session, Model model) {
        requireAdmin(session);
        model.addAttribute("employe", findEmploye(id));
        addFormData(model);
        return "employes/form";
    }

    @PostMapping
    public String save(@ModelAttribute Employe employe, HttpSession session) {
        requireAdmin(session);
        validate(employe);
        if (employeService.existsByMatriculeIgnoreCase(employe.getMatricule().trim())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce matricule existe déjà.");
        }
        if (StringUtils.hasText(employe.getEmail())
                && employeService.existsByEmailIgnoreCase(employe.getEmail().trim())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette adresse courriel existe déjà.");
        }
        if (employe.getUtilisateur() != null && employe.getUtilisateur().getId() != null
                && employeService.existsByUtilisateurId(employe.getUtilisateur().getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce compte est déjà lié à un employé.");
        }
        setRelations(employe);
        employeService.save(employe);
        return "redirect:/employes";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Integer id, @ModelAttribute Employe employe, HttpSession session) {
        requireAdmin(session);
        Employe existing = findEmploye(id);
        validate(employe);
        if (employeService.existsByMatriculeIgnoreCaseAndIdNot(employe.getMatricule().trim(), id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce matricule existe déjà.");
        }
        if (StringUtils.hasText(employe.getEmail())
                && employeService.existsByEmailIgnoreCaseAndIdNot(employe.getEmail().trim(), id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette adresse courriel existe déjà.");
        }
        if (employe.getUtilisateur() != null && employe.getUtilisateur().getId() != null
                && employeService.existsByUtilisateurIdAndIdNot(employe.getUtilisateur().getId(), id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce compte est déjà lié à un autre employé.");
        }
        existing.setMatricule(employe.getMatricule().trim());
        existing.setNom(employe.getNom().trim());
        existing.setPrenom(employe.getPrenom().trim());
        existing.setDateNaissance(employe.getDateNaissance());
        existing.setEmail(StringUtils.hasText(employe.getEmail()) ? employe.getEmail().trim() : null);
        existing.setTelephone(StringUtils.hasText(employe.getTelephone()) ? employe.getTelephone().trim() : null);
        existing.setDateEmbauche(employe.getDateEmbauche());
        existing.setStatutId(employe.getStatutId());
        setRelations(employe);
        existing.setUtilisateur(employe.getUtilisateur());
        employeService.save(existing);
        return "redirect:/employes";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Integer id, HttpSession session) {
        requireAdmin(session);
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
        model.addAttribute("statutsEmployes", statutEmployeService.findAll());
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

    private void validate(Employe employe) {
        if (employe.getMatricule() == null || employe.getMatricule().isBlank()
                || employe.getMatricule().trim().length() > 50) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Le matricule est obligatoire (50 caractères maximum).");
        }
        if (employe.getNom() == null || employe.getNom().isBlank() || employe.getNom().trim().length() > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Le nom est obligatoire (100 caractères maximum).");
        }
        if (employe.getPrenom() == null || employe.getPrenom().isBlank()
                || employe.getPrenom().trim().length() > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Le prénom est obligatoire (100 caractères maximum).");
        }
        if (StringUtils.hasText(employe.getEmail()) && employe.getEmail().trim().length() > 150) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le courriel dépasse 150 caractères.");
        }
        if (StringUtils.hasText(employe.getTelephone()) && employe.getTelephone().trim().length() > 30) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le téléphone dépasse 30 caractères.");
        }
        if (employe.getStatutId() == null
                || statutEmployeService.findById(employe.getStatutId()).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le statut employé est obligatoire.");
        }
    }

    private void setRelations(Employe employe) {
        if (employe.getUtilisateur() != null && employe.getUtilisateur().getId() != null) {
            employe.setUtilisateur(utilisateurService.findById(employe.getUtilisateur().getId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.BAD_REQUEST, "Compte utilisateur invalide.")));
        } else {
            employe.setUtilisateur(null);
        }
    }
}
