package entreprise.si.service;

import entreprise.si.model.DemandeAchat;
import entreprise.si.model.Departement;
import entreprise.si.model.LigneDemande;
import entreprise.si.model.Stock;
import entreprise.si.model.Utilisateur;
import entreprise.si.repository.DemandeAchatRepository;
import entreprise.si.repository.StockRepository;
import entreprise.si.repository.UtilisateurRepository;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DemandeAchatService {

    private static final Map<String, String> ETAPES_SUIVANTES = Map.of(
            "BROUILLON", "SOUMISE",
            "SOUMISE", "VALIDEE",
            "VALIDEE", "ENVOYEE_FOURNISSEURS",
            "ENVOYEE_FOURNISSEURS", "CLOTUREE");

    private final DemandeAchatRepository demandeAchatRepository;
    private final StockRepository stockRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final HistoriqueService historiqueService;

    public DemandeAchatService(DemandeAchatRepository demandeAchatRepository,
                               StockRepository stockRepository,
                               UtilisateurRepository utilisateurRepository,
                               HistoriqueService historiqueService) {
        this.demandeAchatRepository = demandeAchatRepository;
        this.stockRepository = stockRepository;
        this.utilisateurRepository = utilisateurRepository;
        this.historiqueService = historiqueService;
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

    public DemandeAchat getDemandeAvecLignes(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("L'identifiant de la demande est obligatoire.");
        }
        int demandeId = Math.toIntExact(id);
        return demandeAchatRepository.findAvecLignesById(demandeId)
                .orElseThrow(() -> new IllegalArgumentException("Demande introuvable : " + id));
    }

    @Transactional
    public DemandeAchat creer(Departement departement, Utilisateur utilisateur, String motif) {
        return creer(departement, utilisateur, motif, null);
    }

    @Transactional
    public DemandeAchat creer(Departement departement, Utilisateur utilisateur, String motif,
                             LigneDemande ligneInitiale) {
        return creer(departement, utilisateur, motif,
                ligneInitiale == null ? List.of() : List.of(ligneInitiale));
    }

    @Transactional
    public DemandeAchat creer(Departement departement, Utilisateur utilisateur, String motif,
                              List<LigneDemande> lignesInitiales) {
        if (departement == null || utilisateur == null) {
            throw new IllegalArgumentException("Le département et l'utilisateur sont obligatoires.");
        }
        if (motif == null || motif.isBlank()) {
            throw new IllegalArgumentException("Le motif de la demande est obligatoire.");
        }
        List<LigneDemande> lignes = lignesInitiales == null ? List.of() : lignesInitiales;
        HashSet<Integer> produitIds = new HashSet<>();
        for (LigneDemande ligne : lignes) {
            verifierLigne(ligne);
            if (!produitIds.add(ligne.getProduit().getId())) {
                throw new IllegalArgumentException("Un produit ne peut figurer qu'une fois dans une demande.");
            }
        }
        DemandeAchat demande = new DemandeAchat();
        demande.setDepartement(departement);
        demande.setUtilisateur(utilisateur);
        demande.setMotif(motif.trim());
        demande.setStatut("BROUILLON");
        lignes.forEach(demande::ajouterLigne);
        return demandeAchatRepository.save(demande);
    }

    @Transactional
    public DemandeAchat save(DemandeAchat demande) {
        if (demande.getId() != null) {
            DemandeAchat existante = demandeAchatRepository.findById(demande.getId())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Demande introuvable : " + demande.getId()));
            if (!"BROUILLON".equals(existante.getStatut())) {
                throw new IllegalStateException("Seule une demande brouillon peut être modifiée.");
            }
            demande.setStatut(existante.getStatut());
        }
        return demandeAchatRepository.save(demande);
    }

    @Transactional
    public DemandeAchat ajouterLigne(DemandeAchat demande, LigneDemande ligne) {
        if (!"BROUILLON".equals(demande.getStatut())) {
            throw new IllegalStateException("Seule une demande brouillon peut être modifiée.");
        }
        verifierLigne(ligne);
        boolean produitDejaPresent = demande.getLignes().stream()
                .anyMatch(existing -> existing.getProduit().getId().equals(ligne.getProduit().getId()));
        if (produitDejaPresent) {
            throw new IllegalArgumentException("Ce produit figure déjà dans la demande.");
        }
        demande.ajouterLigne(ligne);
        return demandeAchatRepository.save(demande);
    }

    private void verifierLigne(LigneDemande ligne) {
        if (ligne.getQuantiteDemandee() == null || ligne.getQuantiteDemandee() <= 0) {
            throw new IllegalArgumentException("La quantité demandée doit être supérieure à zéro.");
        }
        if (ligne.getProduit() == null) {
            throw new IllegalArgumentException("Le produit est obligatoire.");
        }
        if (ligne.getPrixEstime() != null && ligne.getPrixEstime().signum() < 0) {
            throw new IllegalArgumentException("Le prix estimé ne peut pas être négatif.");
        }
    }

    @Transactional
    public DemandeAchat validerDemande(Integer demandeId) {
        return changerStatut(demandeId, "VALIDEE");
    }

    @Transactional
    public DemandeAchat soumettreDemande(Integer demandeId) {
        return changerStatut(demandeId, "SOUMISE");
    }

    @Transactional
    public DemandeAchat changerStatut(Integer demandeId, String nouveauStatut) {
        if (nouveauStatut == null || !ETAPES_SUIVANTES.containsValue(nouveauStatut)) {
            throw new IllegalArgumentException("Statut invalide : " + nouveauStatut);
        }
        DemandeAchat demande = demandeAchatRepository.findAvecLignesById(demandeId)
                .orElseThrow(() -> new IllegalArgumentException("Demande introuvable : " + demandeId));
        String ancienStatut = demande.getStatut();
        if (!nouveauStatut.equals(ETAPES_SUIVANTES.get(ancienStatut))) {
            throw new IllegalStateException("Transition de statut invalide : "
                    + ancienStatut + " -> " + nouveauStatut);
        }
        if (demande.getLignes().isEmpty()) {
            throw new IllegalStateException("Une demande doit contenir au moins une ligne.");
        }
        demande.setStatut(nouveauStatut);
        DemandeAchat sauvegardee = demandeAchatRepository.save(demande);
        historiqueService.tracerTransition(sauvegardee, ancienStatut, nouveauStatut);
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
        return creerDemandeDepuisStock(stock, utilisateur);
    }

    @Transactional
    public DemandeAchat creerDepuisAlerteStock(Integer stockId, Utilisateur utilisateur) {
        Stock stock = stockRepository.findById(stockId)
                .orElseThrow(() -> new IllegalArgumentException("Stock introuvable : " + stockId));
        if (stock.getQuantite() == null || stock.getQuantite() > stock.getStockMinimum()) {
            throw new IllegalStateException("Ce stock ne déclenche pas d'alerte.");
        }
        if (utilisateur == null) {
            throw new IllegalArgumentException("L'utilisateur est obligatoire.");
        }

        return creerDemandeDepuisStock(stock, utilisateur);
    }

    private DemandeAchat creerDemandeDepuisStock(Stock stock, Utilisateur utilisateur) {
        LigneDemande ligne = new LigneDemande();
        ligne.setProduit(stock.getProduit());
        ligne.setQuantiteDemandee(Math.max(1, stock.getStockMinimum() - stock.getQuantite()));
        DemandeAchat sauvegardee = creer(stock.getDepartement(), utilisateur,
                "Création automatique : stock inférieur ou égal au stock minimum.", ligne);
        historiqueService.tracerTransition(sauvegardee, null, "BROUILLON");
        return sauvegardee;
    }

    @Transactional
    public void deleteById(Integer id) {
        DemandeAchat demande = demandeAchatRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Demande introuvable : " + id));
        if (!"BROUILLON".equals(demande.getStatut())) {
            throw new IllegalStateException("Seule une demande brouillon peut être supprimée.");
        }
        demandeAchatRepository.delete(demande);
    }
}
