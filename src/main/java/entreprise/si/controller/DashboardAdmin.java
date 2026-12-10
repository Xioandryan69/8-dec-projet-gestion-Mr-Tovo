package entreprise.si.controller;

import entreprise.si.model.Utilisateur;
import entreprise.si.repository.CategorieRepository;
import entreprise.si.repository.DemandeAchatRepository;
import entreprise.si.repository.DepartementRepository;
import entreprise.si.repository.EmployeRepository;
import entreprise.si.repository.FournisseurRepository;
import entreprise.si.repository.InventaireRepository;
import entreprise.si.repository.MouvementRepository;
import entreprise.si.repository.ProduitRepository;
import entreprise.si.repository.StockRepository;
import entreprise.si.repository.UtilisateurRepository;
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
public class DashboardAdmin {

    private final ProduitRepository produitRepository;
    private final DemandeAchatRepository demandeAchatRepository;
    private final DepartementRepository departementRepository;
    private final EmployeRepository employeRepository;
    private final FournisseurRepository fournisseurRepository;
    private final InventaireRepository inventaireRepository;
    private final MouvementRepository mouvementRepository;
    private final StockRepository stockRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final CategorieRepository categorieRepository;

    public DashboardAdmin(ProduitRepository produitRepository,
                          DemandeAchatRepository demandeAchatRepository,
                          DepartementRepository departementRepository,
                          EmployeRepository employeRepository,
                          FournisseurRepository fournisseurRepository,
                          InventaireRepository inventaireRepository,
                          MouvementRepository mouvementRepository,
                          StockRepository stockRepository,
                          UtilisateurRepository utilisateurRepository,
                          CategorieRepository categorieRepository) {
        this.produitRepository = produitRepository;
        this.demandeAchatRepository = demandeAchatRepository;
        this.departementRepository = departementRepository;
        this.employeRepository = employeRepository;
        this.fournisseurRepository = fournisseurRepository;
        this.inventaireRepository = inventaireRepository;
        this.mouvementRepository = mouvementRepository;
        this.stockRepository = stockRepository;
        this.utilisateurRepository = utilisateurRepository;
        this.categorieRepository = categorieRepository;
    }

    @GetMapping("/admin")
    public String dashboard(HttpSession session, Model model) {
        Object utilisateurSession = session.getAttribute(AuthInterceptor.SESSION_USER_ATTRIBUTE);
        if (!(utilisateurSession instanceof Utilisateur utilisateur)
                || utilisateur.getRole() == null
                || !Set.of("ADMIN", "ADMINISTRATEUR").contains(
                        utilisateur.getRole().getLibelle().trim().toUpperCase(Locale.ROOT))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Accès réservé à l'administration.");
        }

        model.addAttribute("nombreProduits", produitRepository.count());
        model.addAttribute("nombreFournisseurs", fournisseurRepository.count());
        model.addAttribute("nombreUtilisateurs", utilisateurRepository.count());
        model.addAttribute("nombreEmployes", employeRepository.count());
        model.addAttribute("nombreDepartements", departementRepository.count());
        model.addAttribute("nombreCategories", categorieRepository.count());
        model.addAttribute("nombreDemandes", demandeAchatRepository.count());
        model.addAttribute("demandesEnAttente", demandeAchatRepository.countByStatut("EN_ATTENTE_GESTIONNAIRE"));
        model.addAttribute("stocksEnAlerte", stockRepository.countStocksEnAlerte());
        model.addAttribute("nombreMouvements", mouvementRepository.count());
        model.addAttribute("nombreInventaires", inventaireRepository.count());
        return "admin/dashboard";
    }
}
