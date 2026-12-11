package entreprise.si.controller;

import entreprise.si.model.Utilisateur;
import entreprise.si.security.AuthInterceptor;
import jakarta.servlet.http.HttpSession;
import java.util.Locale;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    @GetMapping("/")
    public String home(HttpSession session) {
        Object user = session.getAttribute(AuthInterceptor.SESSION_USER_ATTRIBUTE);
        if (user instanceof Utilisateur u && u.getRole() != null) {
            String role = u.getRole().getLibelle() == null ? "" : u.getRole().getLibelle().trim().toUpperCase(Locale.ROOT);
            if ("ADMIN".equals(role) || "ADMINISTRATEUR".equals(role)) {
                return "redirect:/admin";
            }
            if ("GESTIONNAIRE".equals(role)) {
                return "redirect:/manager";
            }
            // default fallback
            return "redirect:/login";
        }
        return "redirect:/login";
    }
}
