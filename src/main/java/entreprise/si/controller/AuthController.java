package entreprise.si.controller;

import entreprise.si.model.Utilisateur;
import entreprise.si.security.AuthInterceptor;
import entreprise.si.service.UtilisateurService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.Optional;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AuthController {

    private final UtilisateurService utilisateurService;

    public AuthController(UtilisateurService utilisateurService) {
        this.utilisateurService = utilisateurService;
    }


    @GetMapping("/login")
    public String loginPage(@RequestParam(required = false) String error,
                            @RequestParam(required = false) String logout,
                            Model model) {
        if (error != null) {
            model.addAttribute("errorMessage", "Identifiant ou mot de passe incorrect.");
        }
        if (logout != null) {
            model.addAttribute("logoutMessage", "Vous avez été déconnecté.");
        }
        return "authentification/login";
    }

    @PostMapping("/login")
    public String login(@RequestParam("login") String login,
                        @RequestParam("motDePasse") String motDePasse,
                        HttpServletRequest request,
                        Model model) {

        Optional<Utilisateur> opt = utilisateurService.findByLogin(login);
        if (opt.isEmpty()
                || !utilisateurService.estActif(opt.get())
                || !utilisateurService.verifierMotDePasse(motDePasse, opt.get())) {
            model.addAttribute(
                    "errorMessage", "Identifiant, mot de passe ou compte inactif.");
            return "authentification/login";
        }

        Utilisateur utilisateur = opt.get();
        HttpSession ancienneSession = request.getSession(false);
        if (ancienneSession != null) {
            ancienneSession.invalidate();
        }
        HttpSession session = request.getSession(true);
        session.setAttribute(AuthInterceptor.SESSION_USER_ATTRIBUTE, utilisateur);
        if(utilisateur.getRole().getLibelle().equals("GESTIONNAIRE")) {
            return "redirect:/gestionnaire";
        }
        return "redirect:/admin";
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/login?logout=true";
    }


}