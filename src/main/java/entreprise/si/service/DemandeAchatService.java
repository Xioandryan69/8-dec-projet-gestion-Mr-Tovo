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
import java.util.Optional;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DemandeAchatService {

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
        if (demande.getId() == null) {
            demande.setStatut("BROUILLON");
        }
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
    public DemandeAchat validerParGestionnaire(Integer demandeId, Integer gestionnaireId) {
        DemandeAchat demande = getDemandeForUpdate(demandeId);
        Utilisateur gestionnaire = utilisateurRepository.findById(gestionnaireId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "Gestionnaire introuvable."));

        String role = gestionnaire.getRole() == null ? null : gestionnaire.getRole().getLibelle();
        String roleNormalise = role == null ? "" : role.trim().toUpperCase(java.util.Locale.ROOT);
        if (!Set.of("GESTIONNAIRE", "ADMIN", "ADMINISTRATEUR").contains(roleNormalise)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Seul un gestionnaire ou administrateur peut valider.");
        }
        if (!"BROUILLON".equals(demande.getStatut())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Seule une demande brouillon peut être validée.");
        }
        if (demande.getLignes().isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Une demande doit contenir au moins une ligne.");
        }
        return transition(
                demande,
                "VALIDEE",
                gestionnaire,
                "VALIDATION_DEMANDE");
    }

    @Transactional
    public DemandeAchat annuler(Integer demandeId, Integer acteurId) {
        DemandeAchat demande = getDemandeForUpdate(demandeId);
        Utilisateur acteur = utilisateurRepository.findById(acteurId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "Utilisateur introuvable."));
        String role = acteur.getRole() == null ? null : acteur.getRole().getLibelle();
        String roleNormalise = role == null ? "" : role.trim().toUpperCase(java.util.Locale.ROOT);
        boolean estGestionnaire = Set.of("GESTIONNAIRE", "ADMIN", "ADMINISTRATEUR")
                .contains(roleNormalise);
        boolean estProprietaire = demande.getUtilisateur() != null
                && demande.getUtilisateur().getId().equals(acteurId);
        if (!estProprietaire && !estGestionnaire) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Seul le demandeur ou un gestionnaire peut annuler la demande.");
        }
        if (!"BROUILLON".equals(demande.getStatut())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Seule une demande brouillon peut être annulée.");
        }
        return transition(demande, "ANNULEE", acteur, "ANNULATION_DEMANDE");
    }

    @Transactional
    public DemandeAchat creerDepuisAlerteStock(Integer stockId, Integer utilisateurId) {
        Stock stock = stockRepository.findById(stockId)
                .orElseThrow(() -> new IllegalArgumentException("Stock introuvable : " + stockId));
        if (stock.getQuantite() == null || stock.getQuantite() > stock.getStockMinimum()) {
            throw new IllegalStateException("Ce stock ne déclenche pas d'alerte.");
        }

        List<DemandeAchat> brouillons = demandeAchatRepository.findBrouillonByDepartementAndProduit(
                stock.getDepartement().getId(), stock.getProduit().getId());
        if (!brouillons.isEmpty()) {
            return brouillons.get(0);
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

    private DemandeAchat getDemandeForUpdate(Integer demandeId) {
        demandeAchatRepository.findByIdForUpdate(demandeId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Demande introuvable : " + demandeId));
        return getDemande(demandeId);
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
