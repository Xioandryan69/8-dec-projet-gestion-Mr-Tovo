package entreprise.si.service;

import entreprise.si.model.DetailInventaire;
import entreprise.si.model.DetailMouvement;
import entreprise.si.model.Historique;
import entreprise.si.model.Inventaire;
import entreprise.si.model.Mouvement;
import entreprise.si.model.Stock;
import entreprise.si.repository.DetailInventaireRepository;
import entreprise.si.repository.DetailMouvementRepository;
import entreprise.si.repository.HistoriqueRepository;
import entreprise.si.repository.InventaireRepository;
import entreprise.si.repository.MouvementRepository;
import entreprise.si.repository.StockRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InventaireService {

    private final InventaireRepository inventaireRepository;
    private final DetailInventaireRepository detailInventaireRepository;
    private final StockRepository stockRepository;
    private final MouvementRepository mouvementRepository;
    private final DetailMouvementRepository detailMouvementRepository;
    private final HistoriqueRepository historiqueRepository;

    public InventaireService(InventaireRepository inventaireRepository,
                             DetailInventaireRepository detailInventaireRepository,
                             StockRepository stockRepository,
                             MouvementRepository mouvementRepository,
                             DetailMouvementRepository detailMouvementRepository,
                             HistoriqueRepository historiqueRepository) {
        this.inventaireRepository = inventaireRepository;
        this.detailInventaireRepository = detailInventaireRepository;
        this.stockRepository = stockRepository;
        this.mouvementRepository = mouvementRepository;
        this.detailMouvementRepository = detailMouvementRepository;
        this.historiqueRepository = historiqueRepository;
    }

    public List<Inventaire> findAll() {
        return inventaireRepository.findAllAvecRelations();
    }

    public Optional<Inventaire> findById(Integer id) {
        return inventaireRepository.findAvecRelationsById(id);
    }

    public Inventaire save(Inventaire inventaire) {
        return inventaireRepository.save(inventaire);
    }

    public void deleteById(Integer id) {
        inventaireRepository.deleteById(id);
    }

    @Transactional
    public Inventaire validerEtAjuster(Integer inventaireId) {
        Inventaire inventaire = inventaireRepository.findAvecRelationsByIdForUpdate(inventaireId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Inventaire introuvable : " + inventaireId));
        if (!"EN_COURS".equals(inventaire.getStatut())) {
            throw new IllegalStateException("Seul un inventaire en cours peut être validé.");
        }

        List<DetailInventaire> details = detailInventaireRepository
                .findByInventaireIdAvecProduits(inventaireId);
        if (details.isEmpty()) {
            throw new IllegalStateException("Un inventaire doit contenir au moins un produit.");
        }

        List<Ajustement> entrees = new java.util.ArrayList<>();
        List<Ajustement> sorties = new java.util.ArrayList<>();
        for (DetailInventaire detail : details) {
            Integer quantitePhysique = detail.getQuantitePhysique();
            if (quantitePhysique == null || quantitePhysique < 0) {
                throw new IllegalStateException("La quantité physique doit être positive ou nulle.");
            }

            Stock stock = stockRepository.findByProduitIdAndDepartementIdForUpdate(
                            detail.getProduit().getId(), inventaire.getDepartement().getId())
                    .orElseGet(() -> {
                        Stock nouveauStock = new Stock();
                        nouveauStock.setProduit(detail.getProduit());
                        nouveauStock.setDepartement(inventaire.getDepartement());
                        nouveauStock.setQuantite(0);
                        nouveauStock.setStockMinimum(0);
                        return nouveauStock;
                    });

            int ancienneQuantite = stock.getQuantite() == null ? 0 : stock.getQuantite();
            int ecart = quantitePhysique - ancienneQuantite;
            if (ecart == 0) {
                continue;
            }

            stock.setQuantite(quantitePhysique);
            stockRepository.save(stock);
            Ajustement ajustement = new Ajustement(detail, ancienneQuantite, quantitePhysique, Math.abs(ecart));
            if (ecart > 0) {
                entrees.add(ajustement);
            } else {
                sorties.add(ajustement);
            }
        }

        enregistrerMouvement(inventaire, "ENTREE", entrees);
        enregistrerMouvement(inventaire, "SORTIE", sorties);
        inventaire.setStatut("VALIDE");
        return inventaireRepository.save(inventaire);
    }

    private void enregistrerMouvement(Inventaire inventaire, String type, List<Ajustement> ajustements) {
        if (ajustements.isEmpty()) {
            return;
        }

        Mouvement mouvement = new Mouvement();
        mouvement.setReference("INV-" + inventaire.getId() + "-" + type);
        mouvement.setType(type);
        mouvement.setMotif("Réajustement de l'inventaire " + inventaire.getReference());
        mouvement.setStatut("VALIDE");
        mouvement.setDepartement(inventaire.getDepartement());
        mouvement.setUtilisateur(inventaire.getUtilisateur());
        mouvement = mouvementRepository.save(mouvement);

        for (Ajustement ajustement : ajustements) {
            DetailInventaire detailInventaire = ajustement.detail();
            DetailMouvement detailMouvement = new DetailMouvement();
            detailMouvement.setMouvement(mouvement);
            detailMouvement.setProduit(detailInventaire.getProduit());
            detailMouvement.setQuantite(ajustement.quantite());
            detailMouvementRepository.save(detailMouvement);

            Historique historique = new Historique();
            historique.setMouvement(mouvement);
            historique.setProduit(detailInventaire.getProduit());
            historique.setDepartement(inventaire.getDepartement());
            historique.setUtilisateur(inventaire.getUtilisateur());
            historique.setTypeMouvement(type);
            historique.setQuantite(ajustement.quantite());
            historique.setAncienneQuantite(ajustement.ancienneQuantite());
            historique.setNouvelleQuantite(ajustement.nouvelleQuantite());
            historique.setMotif("Réajustement inventaire " + inventaire.getReference()
                    + " : quantité physique " + detailInventaire.getQuantitePhysique()
                    + ", écart " + (detailInventaire.getQuantitePhysique()
                    - ajustement.ancienneQuantite()));
            historiqueRepository.save(historique);
        }
    }

    private record Ajustement(DetailInventaire detail, int ancienneQuantite,
                              int nouvelleQuantite, int quantite) {
    }
}
