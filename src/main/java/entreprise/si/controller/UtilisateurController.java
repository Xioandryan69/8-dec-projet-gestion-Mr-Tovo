package entreprise.si.controller;

import entreprise.si.model.Utilisateur;
import entreprise.si.service.RoleService;
import entreprise.si.service.StatutUtilisateurService;
import entreprise.si.service.UtilisateurService;
import entreprise.si.repository.UtilisateurRepository;
import entreprise.si.security.AuthInterceptor;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/utilisateurs")
public class UtilisateurController {

    private final UtilisateurService utilisateurService;
    private final RoleService roleService;
    private final StatutUtilisateurService statutUtilisateurService;
    private final UtilisateurRepository utilisateurRepository;

    public UtilisateurController(UtilisateurService utilisateurService,
                                 RoleService roleService,
                                 StatutUtilisateurService statutUtilisateurService,
                                 UtilisateurRepository utilisateurRepository) {
        this.utilisateurService = utilisateurService;
        this.roleService = roleService;
        this.statutUtilisateurService = statutUtilisateurService;
        this.utilisateurRepository = utilisateurRepository;
    }

    @GetMapping
    public String list(HttpSession session, Model model) {
        requireAdmin(session);
        model.addAttribute("utilisateurs", utilisateurRepository.findAllByOrderByLoginAsc());
        model.addAttribute("statuts", statutUtilisateurService.findAll().stream()
                .collect(Collectors.toMap(
                        statut -> statut.getId(),
                        statut -> statut.getLibelle())));
        return "utilisateurs/list";
    }

    @GetMapping("/new")
    public String createForm(HttpSession session, Model model) {
        requireAdmin(session);
        Utilisateur utilisateur = new Utilisateur();
        utilisateur.setStatutId(statutUtilisateurService.findAll().stream()
                .filter(statut -> "ACTIF".equalsIgnoreCase(statut.getLibelle()))
                .map(statut -> statut.getId())
                .findFirst()
                .orElse(null));
        model.addAttribute("utilisateur", utilisateur);
        addFormData(model);
        return "utilisateurs/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Integer id, HttpSession session, Model model) {
        requireAdmin(session);
        model.addAttribute("utilisateur", findUtilisateur(id));
        addFormData(model);
        return "utilisateurs/form";
    }

    @PostMapping
    public String save(@ModelAttribute Utilisateur utilisateur, HttpSession session) {
        requireAdmin(session);
        validateUtilisateur(utilisateur, true);
        if (utilisateurRepository.existsByLoginIgnoreCase(utilisateur.getLogin().trim())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cet identifiant existe déjà.");
        }
        utilisateur.setLogin(utilisateur.getLogin().trim());
        utilisateur.setRole(roleService.findById(utilisateur.getRole().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rôle invalide.")));
        requireValidStatus(utilisateur.getStatutId());
        utilisateurService.save(utilisateur);
        return "redirect:/utilisateurs";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Integer id,
                         @ModelAttribute Utilisateur utilisateur,
                         HttpSession session) {
        Utilisateur administrateur = requireAdmin(session);
        Utilisateur existing = findUtilisateur(id);
        validateUtilisateur(utilisateur, false);
        if (utilisateurRepository.existsByLoginIgnoreCaseAndIdNot(
                utilisateur.getLogin().trim(), id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cet identifiant existe déjà.");
        }
        if (isSelf(administrateur, existing)
                && !utilisateur.getStatutId().equals(existing.getStatutId())) {
            boolean actif = statutUtilisateurService.findById(utilisateur.getStatutId())
                    .map(statut -> "ACTIF".equalsIgnoreCase(statut.getLibelle()))
                    .orElse(false);
            if (!actif) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "Vous ne pouvez pas désactiver votre propre compte.");
            }
        }
        existing.setLogin(utilisateur.getLogin().trim());
        existing.setRole(roleService.findById(utilisateur.getRole().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rôle invalide.")));
        requireValidStatus(utilisateur.getStatutId());
        existing.setStatutId(utilisateur.getStatutId());
        String nouveauMotDePasse = utilisateur.getMotDePasse();
        if (StringUtils.hasText(nouveauMotDePasse)) {
            existing.setMotDePasse(nouveauMotDePasse);
        }

        utilisateurService.save(existing);
        return "redirect:/utilisateurs";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Integer id, HttpSession session) {
        Utilisateur administrateur = requireAdmin(session);
        if (isSelf(administrateur, findUtilisateur(id))) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Vous ne pouvez pas supprimer votre propre compte.");
        }
        utilisateurService.deleteById(id);
        return "redirect:/utilisateurs";
    }

    private Utilisateur findUtilisateur(Integer id) {
        return utilisateurService.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Utilisateur introuvable : " + id));
    }

    private void addFormData(Model model) {
        model.addAttribute("roles", roleService.findAll());
        model.addAttribute("statutsUtilisateurs", statutUtilisateurService.findAll());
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

    private void validateUtilisateur(Utilisateur utilisateur, boolean motDePasseObligatoire) {
        if (utilisateur.getLogin() == null || utilisateur.getLogin().isBlank()
                || utilisateur.getLogin().trim().length() > 80) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "L'identifiant est obligatoire (80 caractères maximum).");
        }
        if (motDePasseObligatoire && !StringUtils.hasText(utilisateur.getMotDePasse())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le mot de passe est obligatoire.");
        }
        if (utilisateur.getRole() == null || utilisateur.getRole().getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le rôle est obligatoire.");
        }
        if (utilisateur.getStatutId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le statut est obligatoire.");
        }
    }

    private void requireValidStatus(Integer statutId) {
        if (statutUtilisateurService.findById(statutId).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Statut utilisateur invalide.");
        }
    }

    private boolean isSelf(Utilisateur admin, Utilisateur target) {
        return admin.getId() != null && admin.getId().equals(target.getId());
    }
}
