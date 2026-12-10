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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DemandeAchatService {

    private static final Set<String> STATUTS_VALIDES = Set.of(
            "BROUILLON", "ENVOYEE", "EN_EVALUATION", "VALIDEE_GESTIONNAIRE", "LIVREE", "CLOTUREE", "ANNULEE");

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
    public DemandeAchat validerDemande(Integer demandeId) {
        DemandeAchat demande = demandeAchatRepository.findAvecLignesById(demandeId)
                .orElseThrow(() -> new IllegalArgumentException("Demande introuvable : " + demandeId));
        if (demande.getLignes().isEmpty()) {
            throw new IllegalStateException("Une demande doit contenir au moins une ligne.");
        }
        return changerStatut(demandeId, "ENVOYEE");
    }

    @Transactional
    public DemandeAchat changerStatut(Integer demandeId, String nouveauStatut) {
        if (!STATUTS_VALIDES.contains(nouveauStatut)) {
            throw new IllegalArgumentException("Statut invalide : " + nouveauStatut);
        }
        DemandeAchat demande = demandeAchatRepository.findAvecLignesById(demandeId)
                .orElseThrow(() -> new IllegalArgumentException("Demande introuvable : " + demandeId));
        String ancienStatut = demande.getStatut();
        demande.setStatut(nouveauStatut);
        DemandeAchat sauvegardee = demandeAchatRepository.save(demande);
        tracerTransition(sauvegardee, ancienStatut, nouveauStatut);
        return sauvegardee;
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
        tracerTransition(sauvegardee, null, "BROUILLON");
        return sauvegardee;
    }

    @Transactional
    public void deleteById(Integer id) {
        demandeAchatRepository.deleteById(id);
    }

    private void tracerTransition(DemandeAchat demande, String ancienStatut, String nouveauStatut) {
        for (LigneDemande ligne : demande.getLignes()) {
            Historique historique = new Historique();
            historique.setProduit(ligne.getProduit());
            historique.setDepartement(demande.getDepartement());
            historique.setUtilisateur(demande.getUtilisateur());
            historique.setTypeMouvement("DEMANDE_ACHAT");
            historique.setQuantite(ligne.getQuantite());
            historique.setMotif("Demande #" + demande.getId()
                    + " : " + (ancienStatut == null ? "créée" : ancienStatut + " -> " + nouveauStatut));
            historiqueRepository.save(historique);
        }
    }
}
