package entreprise.si.service;

import entreprise.si.model.DetailMouvement;
import entreprise.si.model.DemandeAchat;
import entreprise.si.model.Historique;
import entreprise.si.model.LigneDemande;
import entreprise.si.model.Mouvement;
import entreprise.si.model.Stock;
import entreprise.si.model.Utilisateur;
import entreprise.si.repository.DetailMouvementRepository;
import entreprise.si.repository.DemandeAchatRepository;
import entreprise.si.repository.HistoriqueRepository;
import entreprise.si.repository.MouvementRepository;
import entreprise.si.repository.StockRepository;
import entreprise.si.repository.UtilisateurRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SatisfactionStockService {

    private final DemandeAchatRepository demandeAchatRepository;
    private final StockRepository stockRepository;
    private final MouvementRepository mouvementRepository;
    private final DetailMouvementRepository detailMouvementRepository;
    private final HistoriqueRepository historiqueRepository;
    private final UtilisateurRepository utilisateurRepository;

    public SatisfactionStockService(DemandeAchatRepository demandeAchatRepository,
                                    StockRepository stockRepository,
                                    MouvementRepository mouvementRepository,
                                    DetailMouvementRepository detailMouvementRepository,
                                    HistoriqueRepository historiqueRepository,
                                    UtilisateurRepository utilisateurRepository) {
        this.demandeAchatRepository = demandeAchatRepository;
        this.stockRepository = stockRepository;
        this.mouvementRepository = mouvementRepository;
        this.detailMouvementRepository = detailMouvementRepository;
        this.historiqueRepository = historiqueRepository;
        this.utilisateurRepository = utilisateurRepository;
    }

    @Transactional
    public Mouvement satisfaireDepuisStock(Integer demandeId, Integer utilisateurId) {
        demandeAchatRepository.findByIdForUpdate(demandeId)
                .orElseThrow(() -> new IllegalArgumentException("Demande introuvable : " + demandeId));
        DemandeAchat demande = demandeAchatRepository.findAvecLignesById(demandeId)
                .orElseThrow(() -> new IllegalArgumentException("Demande introuvable : " + demandeId));

        if (!"VALIDEE".equals(demande.getStatut())) {
            throw new IllegalStateException("Seule une demande validée peut être satisfaite depuis le stock.");
        }
        if (demande.getLignes().isEmpty()) {
            throw new IllegalStateException("Une demande doit contenir au moins une ligne.");
        }
        if (mouvementRepository.existsByReferenceStartingWith("SORT-DA-" + demandeId + "-")) {
            throw new IllegalStateException("Cette demande a déjà été satisfaite depuis le stock.");
        }

        Utilisateur utilisateur = null;
        if (utilisateurId != null) {
            utilisateur = utilisateurRepository.findById(utilisateurId)
                    .orElseThrow(() -> new IllegalArgumentException("Utilisateur introuvable : " + utilisateurId));
        }

        for (LigneDemande ligne : demande.getLignes()) {
            Stock stock = stockRepository.findByProduitIdAndDepartementId(
                            ligne.getProduit().getId(), demande.getDepartement().getId())
                    .orElse(null);
            int disponible = stock == null || stock.getQuantite() == null ? 0 : stock.getQuantite();
            if (disponible < ligne.getQuantite()) {
                return null;
            }
        }

        Mouvement mouvement = new Mouvement();
        mouvement.setReference("SORT-DA-" + demandeId + "-" + UUID.randomUUID());
        mouvement.setType("SORTIE");
        mouvement.setMotif("Satisfaction interne de la demande d'achat #" + demandeId);
        mouvement.setStatut("VALIDE");
        mouvement.setDepartement(demande.getDepartement());
        mouvement.setUtilisateur(utilisateur);
        mouvement = mouvementRepository.save(mouvement);

        for (LigneDemande ligne : demande.getLignes()) {
            Stock stock = stockRepository.findByProduitIdAndDepartementId(
                            ligne.getProduit().getId(), demande.getDepartement().getId())
                    .orElseThrow(() -> new IllegalStateException("Stock introuvable pendant la satisfaction."));

            int ancienneQuantite = stock.getQuantite() == null ? 0 : stock.getQuantite();
            int nouvelleQuantite = ancienneQuantite - ligne.getQuantite();
            stock.setQuantite(nouvelleQuantite);
            stockRepository.save(stock);

            DetailMouvement detail = new DetailMouvement();
            detail.setMouvement(mouvement);
            detail.setProduit(ligne.getProduit());
            detail.setQuantite(ligne.getQuantite());
            detailMouvementRepository.save(detail);

            Historique historique = new Historique();
            historique.setMouvement(mouvement);
            historique.setProduit(ligne.getProduit());
            historique.setDepartement(demande.getDepartement());
            historique.setUtilisateur(utilisateur);
            historique.setTypeMouvement("SORTIE");
            historique.setQuantite(ligne.getQuantite());
            historique.setAncienneQuantite(ancienneQuantite);
            historique.setNouvelleQuantite(nouvelleQuantite);
            historique.setMotif("Satisfaction interne de la demande d'achat #" + demandeId
                    + " : produit #" + ligne.getProduit().getId());
            historiqueRepository.save(historique);
        }

        return mouvement;
    }
}
