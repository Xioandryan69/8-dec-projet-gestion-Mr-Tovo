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
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LivraisonService {

    private final DemandeAchatRepository demandeAchatRepository;
    private final MouvementRepository mouvementRepository;
    private final DetailMouvementRepository detailMouvementRepository;
    private final StockRepository stockRepository;
    private final HistoriqueRepository historiqueRepository;
    private final UtilisateurRepository utilisateurRepository;

    public LivraisonService(DemandeAchatRepository demandeAchatRepository,
                            MouvementRepository mouvementRepository,
                            DetailMouvementRepository detailMouvementRepository,
                            StockRepository stockRepository,
                            HistoriqueRepository historiqueRepository,
                            UtilisateurRepository utilisateurRepository) {
        this.demandeAchatRepository = demandeAchatRepository;
        this.mouvementRepository = mouvementRepository;
        this.detailMouvementRepository = detailMouvementRepository;
        this.stockRepository = stockRepository;
        this.historiqueRepository = historiqueRepository;
        this.utilisateurRepository = utilisateurRepository;
    }

    @Transactional
    public Mouvement enregistrerLivraison(Integer demandeId,
                                          Map<Integer, Integer> quantitesLivrees,
                                          Integer utilisateurId) {
        if (quantitesLivrees == null || quantitesLivrees.isEmpty()) {
            throw new IllegalArgumentException("Au moins une quantité livrée est requise.");
        }

        DemandeAchat demande = demandeAchatRepository.findAvecLignesById(demandeId)
                .orElseThrow(() -> new IllegalArgumentException("Demande introuvable : " + demandeId));

        if ("CLOTUREE".equals(demande.getStatut()) || "LIVREE".equals(demande.getStatut())) {
            throw new IllegalStateException("Cette demande a déjà été livrée.");
        }

        Utilisateur utilisateur = utilisateurId == null ? null
                : utilisateurRepository.findById(utilisateurId)
                        .orElseThrow(() -> new IllegalArgumentException("Utilisateur introuvable : " + utilisateurId));

        Mouvement mouvement = new Mouvement();
        mouvement.setReference("LIV-DA-" + demandeId + "-" + UUID.randomUUID());
        mouvement.setType("ENTREE");
        mouvement.setMotif("Réception de la livraison de la demande d'achat #" + demandeId);
        mouvement.setStatut("VALIDE");
        mouvement.setDepartement(demande.getDepartement());
        mouvement.setUtilisateur(utilisateur);
        mouvement = mouvementRepository.save(mouvement);

        Set<Integer> produitsTraites = new HashSet<>();
        boolean livraisonComplete = true;

        for (LigneDemande ligne : demande.getLignes()) {
            Integer produitId = ligne.getProduit().getId();
            Integer quantiteLivree = quantitesLivrees.get(produitId);

            if (quantiteLivree == null) {
                livraisonComplete = false;
                continue;
            }
            if (quantiteLivree <= 0) {
                throw new IllegalArgumentException("La quantité livrée doit être supérieure à zéro pour le produit #" + produitId);
            }
            String motifPrefix = "Livraison de la demande d'achat #" + demandeId
                    + " : produit #" + produitId;
            Long quantiteDejaLivree = historiqueRepository.sumQuantitesLivrees(produitId, motifPrefix);
            int dejaLivree = quantiteDejaLivree == null ? 0 : quantiteDejaLivree.intValue();
            if (dejaLivree + quantiteLivree > ligne.getQuantite()) {
                throw new IllegalArgumentException("La quantité livrée dépasse la quantité demandée pour le produit #" + produitId);
            }

            produitsTraites.add(produitId);
            if (dejaLivree + quantiteLivree < ligne.getQuantite()) {
                livraisonComplete = false;
            }

            DetailMouvement detail = new DetailMouvement();
            detail.setMouvement(mouvement);
            detail.setProduit(ligne.getProduit());
            detail.setQuantite(quantiteLivree);
            detailMouvementRepository.save(detail);

            Stock stock = stockRepository.findByProduitIdAndDepartementId(produitId, demande.getDepartement().getId())
                    .orElseGet(() -> {
                        Stock nouveauStock = new Stock();
                        nouveauStock.setProduit(ligne.getProduit());
                        nouveauStock.setDepartement(demande.getDepartement());
                        nouveauStock.setQuantite(0);
                        nouveauStock.setStockMinimum(0);
                        return nouveauStock;
                    });

            Integer ancienneQuantite = stock.getQuantite() == null ? 0 : stock.getQuantite();
            int nouvelleQuantite = ancienneQuantite + quantiteLivree;
            stock.setQuantite(nouvelleQuantite);
            stockRepository.save(stock);

            Historique historique = new Historique();
            historique.setMouvement(mouvement);
            historique.setProduit(ligne.getProduit());
            historique.setDepartement(demande.getDepartement());
            historique.setUtilisateur(utilisateur);
            historique.setTypeMouvement("ENTREE");
            historique.setQuantite(quantiteLivree);
            historique.setAncienneQuantite(ancienneQuantite);
            historique.setNouvelleQuantite(nouvelleQuantite);
            historique.setMotif("Livraison de la demande d'achat #" + demandeId
                    + " : produit #" + produitId);
            historiqueRepository.save(historique);
        }

        for (Integer produitId : quantitesLivrees.keySet()) {
            if (!produitsTraites.contains(produitId)) {
                throw new IllegalArgumentException("Le produit #" + produitId
                        + " ne fait pas partie de la demande #" + demandeId);
            }
        }

        demande.setStatut(livraisonComplete ? "CLOTUREE" : "LIVREE");
        demandeAchatRepository.save(demande);

        return mouvement;
    }
}
