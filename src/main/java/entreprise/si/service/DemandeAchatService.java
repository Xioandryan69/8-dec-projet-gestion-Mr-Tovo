package entreprise.si.service;

import entreprise.si.model.DemandeAchat;
import entreprise.si.model.Historique;
import entreprise.si.model.LigneDemande;
import entreprise.si.model.Stock;
import entreprise.si.model.Utilisateur;
import entreprise.si.repository.DemandeAchatRepository;
import entreprise.si.repository.HistoriqueRepository;
import entreprise.si.repository.StockRepository;
import entreprise.si.repository.UtilisateurRepository;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DemandeAchatService {

    private static final Set<String> STATUTS_VALIDES = Set.of(
            "BROUILLON",
            "EN_ATTENTE_GESTIONNAIRE",
            "VALIDEE_GESTIONNAIRE",
            "ENVOYEE",
            "EN_EVALUATION",
            "CLOTUREE",
            "ANNULEE");

    private final DemandeAchatRepository demandeAchatRepository;
    private final StockRepository stockRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final HistoriqueRepository historiqueRepository;

    public DemandeAchatService(DemandeAchatRepository demandeAchatRepository,
                               StockRepository stockRepository,
                               UtilisateurRepository utilisateurRepository,
                               HistoriqueRepository historiqueRepository) {
        this.demandeAchatRepository = demandeAchatRepository;
        this.stockRepository = stockRepository;
        this.utilisateurRepository = utilisateurRepository;
        this.historiqueRepository = historiqueRepository;
    }

    public List<DemandeAchat> findAll() {
        return demandeAchatRepository.findAllAvecLignes();
    }

    public Optional<DemandeAchat> findById(Integer id) {
        return demandeAchatRepository.findById(id);
    }

    public Optional<DemandeAchat> getDemandeAvecLignes(Integer id) {
        return demandeAchatRepository.findAvecLignesById(id);
    }

    @Transactional
    public DemandeAchat save(DemandeAchat demande) {
        return demandeAchatRepository.save(demande);
    }

    @Transactional
    public DemandeAchat ajouterLigne(DemandeAchat demande, LigneDemande ligne) {
        if (ligne.getQuantite() == null || ligne.getQuantite() <= 0) {
            throw new IllegalArgumentException("La quantité demandée doit être supérieure à zéro.");
        }
        demande.ajouterLigne(ligne);
        return demandeAchatRepository.save(demande);
    }

    @Transactional
    public DemandeAchat soumettreAuGestionnaire(Integer demandeId, Integer demandeurId) {
        DemandeAchat demande = getDemande(demandeId);
        if (demande.getUtilisateur() == null
                || !demande.getUtilisateur().getId().equals(demandeurId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Seul le demandeur peut soumettre cette demande.");
        }
        if (!"BROUILLON".equals(demande.getStatut())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Seule une demande brouillon peut être soumise.");
        }
        if (demande.getLignes().isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Une demande doit contenir au moins une ligne.");
        }
        return transition(
                demande,
                "EN_ATTENTE_GESTIONNAIRE",
                demande.getUtilisateur(),
                "SOUMISSION_DEMANDEUR");
    }

    @Transactional
    public DemandeAchat validerParGestionnaire(Integer demandeId, Integer gestionnaireId) {
        DemandeAchat demande = getDemande(demandeId);
        Utilisateur gestionnaire = utilisateurRepository.findById(gestionnaireId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "Gestionnaire introuvable."));

        String role = gestionnaire.getRole().getLibelle();
        String roleNormalise = role == null ? "" : role.trim().toUpperCase(Locale.ROOT);
        if (!Set.of("GESTIONNAIRE", "ADMIN", "ADMINISTRATEUR").contains(roleNormalise)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Seul un gestionnaire ou administrateur peut valider.");
        }
        if (!"EN_ATTENTE_GESTIONNAIRE".equals(demande.getStatut())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "La demande n'attend pas une validation gestionnaire.");
        }
        if (demande.getLignes().isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Une demande doit contenir au moins une ligne.");
        }
        return transition(
                demande,
                "VALIDEE_GESTIONNAIRE",
                gestionnaire,
                "VALIDATION_GESTIONNAIRE");
    }

    @Transactional
    public void changerStatut(Integer demandeId, String nouveauStatut) {
        if (!STATUTS_VALIDES.contains(nouveauStatut)) {
            throw new IllegalArgumentException("Statut invalide : " + nouveauStatut);
        }
        DemandeAchat demande = getDemande(demandeId);
        String ancienStatut = demande.getStatut();
        demande.setStatut(nouveauStatut);
        DemandeAchat sauvegardee = demandeAchatRepository.save(demande);
        tracerTransition(
                sauvegardee, ancienStatut, nouveauStatut, demande.getUtilisateur(), "DEMANDE_ACHAT");
    }

    @Transactional
    public DemandeAchat creerDepuisAlerteStock(Integer stockId, Integer utilisateurId) {
        Stock stock = stockRepository.findById(stockId)
                .orElseThrow(() -> new IllegalArgumentException("Stock introuvable : " + stockId));
        if (stock.getQuantite() == null || stock.getQuantite() > stock.getStockMinimum()) {
            throw new IllegalStateException("Ce stock ne déclenche pas d'alerte.");
        }

        Utilisateur utilisateur = utilisateurRepository.findById(utilisateurId)
                .orElseThrow(() -> new IllegalArgumentException("Utilisateur introuvable : " + utilisateurId));

        DemandeAchat demande = new DemandeAchat();
        demande.setDepartement(stock.getDepartement());
        demande.setUtilisateur(utilisateur);
        demande.setMotif("Création automatique : stock inférieur ou égal au stock minimum.");

        LigneDemande ligne = new LigneDemande();
        ligne.setProduit(stock.getProduit());
        int quantiteSouhaitee = Math.max(1, stock.getStockMinimum() - stock.getQuantite());
        ligne.setQuantite(quantiteSouhaitee);
        demande.ajouterLigne(ligne);

        DemandeAchat sauvegardee = demandeAchatRepository.save(demande);
        tracerTransition(
                sauvegardee, null, "BROUILLON", utilisateur, "DEMANDE_ACHAT");
        return sauvegardee;
    }

    @Transactional
    public void deleteById(Integer id) {
        demandeAchatRepository.deleteById(id);
    }

    private DemandeAchat getDemande(Integer demandeId) {
        return demandeAchatRepository.findAvecLignesById(demandeId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Demande introuvable : " + demandeId));
    }

    private DemandeAchat transition(DemandeAchat demande,
                                    String nouveauStatut,
                                    Utilisateur acteur,
                                    String typeAction) {
        String ancienStatut = demande.getStatut();
        demande.setStatut(nouveauStatut);
        DemandeAchat sauvegardee = demandeAchatRepository.save(demande);
        tracerTransition(sauvegardee, ancienStatut, nouveauStatut, acteur, typeAction);
        return sauvegardee;
    }

    private void tracerTransition(DemandeAchat demande,
                                  String ancienStatut,
                                  String nouveauStatut,
                                  Utilisateur acteur,
                                  String typeAction) {
        for (LigneDemande ligne : demande.getLignes()) {
            Historique historique = new Historique();
            historique.setProduit(ligne.getProduit());
            historique.setDepartement(demande.getDepartement());
            historique.setUtilisateur(acteur);
            historique.setTypeMouvement(typeAction);
            historique.setQuantite(ligne.getQuantite());
            historique.setMotif("Demande #" + demande.getId()
                    + " : " + (ancienStatut == null ? "créée" : ancienStatut + " -> " + nouveauStatut));
            historiqueRepository.save(historique);
        }
    }
}
