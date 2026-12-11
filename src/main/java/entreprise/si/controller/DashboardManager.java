package entreprise.si.controller;

import entreprise.si.model.Utilisateur;
import entreprise.si.repository.DemandeAchatRepository;
import entreprise.si.repository.StockRepository;
import entreprise.si.repository.BonCommandeRepository;
import entreprise.si.repository.BonLivraisonRepository;
import entreprise.si.repository.BonReceptionRepository;
import entreprise.si.repository.BonRetourRepository;
import entreprise.si.repository.FactureRepository;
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
    private static final String STATUT_A_VALIDER = "BROUILLON";

    private final DemandeAchatRepository demandeAchatRepository;
    private final StockRepository stockRepository;
    private final BonCommandeRepository bonCommandeRepository;
    private final BonLivraisonRepository bonLivraisonRepository;
    private final BonReceptionRepository bonReceptionRepository;
    private final BonRetourRepository bonRetourRepository;
    private final FactureRepository factureRepository;

    public DashboardManager(DemandeAchatRepository demandeAchatRepository,
                           StockRepository stockRepository,
                           BonCommandeRepository bonCommandeRepository,
                           BonLivraisonRepository bonLivraisonRepository,
                           BonReceptionRepository bonReceptionRepository,
                           BonRetourRepository bonRetourRepository,
                           FactureRepository factureRepository) {
        this.demandeAchatRepository = demandeAchatRepository;
        this.stockRepository = stockRepository;
        this.bonCommandeRepository = bonCommandeRepository;
        this.bonLivraisonRepository = bonLivraisonRepository;
        this.bonReceptionRepository = bonReceptionRepository;
        this.bonRetourRepository = bonRetourRepository;
        this.factureRepository = factureRepository;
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
                demandeAchatRepository.findAllByStatutAvecLignes(STATUT_A_VALIDER));
        model.addAttribute("nombreDemandesEnAttente",
                demandeAchatRepository.countByStatut(STATUT_A_VALIDER));
        model.addAttribute("stocksEnAlerte", stockRepository.countStocksEnAlerte());
        model.addAttribute("nombreBonsCommande", bonCommandeRepository.count());
        model.addAttribute("nombreBonsLivraison", bonLivraisonRepository.count());
        model.addAttribute("nombreBonsReception", bonReceptionRepository.count());
        model.addAttribute("nombreBonsRetour", bonRetourRepository.count());
        model.addAttribute("nombreFactures", factureRepository.count());
        return "manager/dashboard";
    }
}
