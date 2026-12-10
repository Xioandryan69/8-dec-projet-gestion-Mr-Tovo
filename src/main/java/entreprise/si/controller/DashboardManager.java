package entreprise.si.controller;

import entreprise.si.model.Utilisateur;
import entreprise.si.repository.DemandeAchatRepository;
import entreprise.si.repository.StockRepository;
import entreprise.si.security.AuthInterceptor;
import jakarta.servlet.http.HttpSession;
import java.util.Locale;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.server.ResponseStatusException;

@Controller
public class DashboardManager {

    private static final String ROLE_GESTIONNAIRE = "GESTIONNAIRE";
    private static final String STATUT_EN_ATTENTE = "EN_ATTENTE_GESTIONNAIRE";

    private final DemandeAchatRepository demandeAchatRepository;
    private final StockRepository stockRepository;

    public DashboardManager(DemandeAchatRepository demandeAchatRepository,
                           StockRepository stockRepository) {
        this.demandeAchatRepository = demandeAchatRepository;
        this.stockRepository = stockRepository;
    }

    @GetMapping({"/manager", "/gestionnaire"})
    public String dashboard(HttpSession session, Model model) {
        Object utilisateurSession = session.getAttribute(AuthInterceptor.SESSION_USER_ATTRIBUTE);
        if (!(utilisateurSession instanceof Utilisateur utilisateur)
                || utilisateur.getRole() == null
                || !Set.of(ROLE_GESTIONNAIRE, "ADMIN", "ADMINISTRATEUR").contains(
                        utilisateur.getRole().getLibelle().trim().toUpperCase(Locale.ROOT))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Accès réservé au gestionnaire.");
        }

        model.addAttribute("demandesEnAttente",
                demandeAchatRepository.findAllByStatutAvecLignes(STATUT_EN_ATTENTE));
        model.addAttribute("nombreDemandesEnAttente",
                demandeAchatRepository.countByStatut(STATUT_EN_ATTENTE));
        model.addAttribute("stocksEnAlerte", stockRepository.countStocksEnAlerte());
        return "manager/dashboard";
    }
}
