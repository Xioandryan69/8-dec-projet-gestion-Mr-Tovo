package entreprise.si.service;

import entreprise.si.model.Mouvement;
import entreprise.si.model.DetailMouvement;
import entreprise.si.model.Departement;
import entreprise.si.model.Historique;
import entreprise.si.model.Stock;
import entreprise.si.model.Utilisateur;
import entreprise.si.repository.DetailMouvementRepository;
import entreprise.si.repository.HistoriqueRepository;
import entreprise.si.repository.MouvementRepository;
import entreprise.si.repository.StockRepository;
import java.util.List;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class MouvementService {

    private final MouvementRepository mouvementRepository;
    private final DetailMouvementRepository detailMouvementRepository;
    private final StockRepository stockRepository;
    private final HistoriqueRepository historiqueRepository;

    public MouvementService(MouvementRepository mouvementRepository,
                            DetailMouvementRepository detailMouvementRepository,
                            StockRepository stockRepository,
                            HistoriqueRepository historiqueRepository) {
        this.mouvementRepository = mouvementRepository;
        this.detailMouvementRepository = detailMouvementRepository;
        this.stockRepository = stockRepository;
        this.historiqueRepository = historiqueRepository;
    }

    public List<Mouvement> findAll() {
        return mouvementRepository.findAllWithRelations();
    }

    public Optional<Mouvement> findById(Integer id) {
        return mouvementRepository.findByIdWithRelations(id);
    }

    public Mouvement save(Mouvement mouvement) {
        return mouvementRepository.save(mouvement);
    }

    public void deleteById(Integer id) {
        mouvementRepository.deleteById(id);
    }

    @Transactional
    public Mouvement valider(Integer mouvementId, Utilisateur validateur) {
        verifierValidateur(validateur);
        Mouvement mouvement = mouvementRepository.findByIdForUpdate(mouvementId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Mouvement introuvable : " + mouvementId));
        if (!"BROUILLON".equals(mouvement.getStatut())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Seul un mouvement brouillon peut être validé.");
        }

        List<DetailMouvement> details = detailMouvementRepository.findByMouvementId(mouvementId);
        if (details.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Un mouvement doit contenir au moins un produit.");
        }
        validerDetails(details);

        String type = mouvement.getType();
        if (type == null || !List.of("ENTREE", "SORTIE", "TRANSFERT").contains(type)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Type de mouvement invalide.");
        }
        if ("TRANSFERT".equals(type)
                && (mouvement.getDepartementDestination() == null
                || mouvement.getDepartementDestination().getId() == null
                || mouvement.getDepartementDestination().getId().equals(mouvement.getDepartement().getId()))) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Le transfert doit avoir un département de destination différent.");
        }

        Map<StockKey, Stock> stocks = verrouillerStocks(mouvement, details);
        for (DetailMouvement detail : details) {
            Integer produitId = detail.getProduit().getId();
            Stock stockSource = stocks.get(new StockKey(produitId, mouvement.getDepartement().getId()));
            int ancienneQuantite = stockSource == null || stockSource.getQuantite() == null
                    ? 0 : stockSource.getQuantite();

            if ("SORTIE".equals(type) || "TRANSFERT".equals(type)) {
                if (stockSource == null || ancienneQuantite < detail.getQuantite()) {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Stock insuffisant pour le produit " + detail.getProduit().getLibelle() + ".");
                }
                stockSource.setQuantite(ancienneQuantite - detail.getQuantite());
                stockRepository.save(stockSource);
                tracer(mouvement, detail, validateur, "SORTIE",
                        ancienneQuantite, stockSource.getQuantite(), mouvement.getDepartement());
            }

            if ("ENTREE".equals(type)) {
                Stock stockEntree = stockSource == null
                        ? creerStock(detail, mouvement.getDepartement())
                        : stockSource;
                int ancienneEntree = stockEntree.getQuantite() == null ? 0 : stockEntree.getQuantite();
                stockEntree.setQuantite(ancienneEntree + detail.getQuantite());
                stockRepository.save(stockEntree);
                tracer(mouvement, detail, validateur, "ENTREE",
                        ancienneEntree, stockEntree.getQuantite(), mouvement.getDepartement());
            } else if ("TRANSFERT".equals(type)) {
                Departement destination = mouvement.getDepartementDestination();
                StockKey destinationKey = new StockKey(produitId, destination.getId());
                Stock stockDestination = stocks.get(destinationKey);
                if (stockDestination == null) {
                    stockDestination = creerStock(detail, destination);
                    stocks.put(destinationKey, stockDestination);
                }
                int ancienneDestination = stockDestination.getQuantite() == null
                        ? 0 : stockDestination.getQuantite();
                stockDestination.setQuantite(ancienneDestination + detail.getQuantite());
                stockRepository.save(stockDestination);
                tracer(mouvement, detail, validateur, "ENTREE",
                        ancienneDestination, stockDestination.getQuantite(), destination);
            }

        }

        mouvement.setStatut("VALIDE");
        return mouvementRepository.save(mouvement);
    }

    private Map<StockKey, Stock> verrouillerStocks(Mouvement mouvement, List<DetailMouvement> details) {
        List<Integer> departementIds = new ArrayList<>();
        departementIds.add(mouvement.getDepartement().getId());
        if ("TRANSFERT".equals(mouvement.getType())) {
            departementIds.add(mouvement.getDepartementDestination().getId());
        }
        departementIds.sort(Comparator.naturalOrder());

        Map<StockKey, Stock> stocks = new HashMap<>();
        for (DetailMouvement detail : details.stream()
                .sorted(Comparator.comparing(detail -> detail.getProduit().getId()))
                .toList()) {
            for (Integer departementId : departementIds) {
                stockRepository.findByProduitIdAndDepartementIdForUpdate(detail.getProduit().getId(), departementId)
                        .ifPresent(stock -> stocks.put(new StockKey(detail.getProduit().getId(), departementId), stock));
            }
        }
        return stocks;
    }

    private Stock creerStock(DetailMouvement detail, Departement departement) {
        Stock stock = new Stock();
        stock.setProduit(detail.getProduit());
        stock.setDepartement(departement);
        stock.setQuantite(0);
        stock.setStockMinimum(0);
        return stock;
    }

    private void validerDetails(List<DetailMouvement> details) {
        java.util.Set<Integer> produits = new java.util.HashSet<>();
        for (DetailMouvement detail : details) {
            if (detail.getProduit() == null || detail.getQuantite() == null || detail.getQuantite() <= 0) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Chaque détail doit contenir un produit et une quantité positive.");
            }
            if (!produits.add(detail.getProduit().getId())) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "Un produit ne peut apparaître qu'une fois par mouvement.");
            }
        }
    }

    private void tracer(Mouvement mouvement, DetailMouvement detail, Utilisateur validateur,
                        String type, int ancienneQuantite, int nouvelleQuantite,
                        entreprise.si.model.Departement departement) {
        Historique historique = new Historique();
        historique.setMouvement(mouvement);
        historique.setProduit(detail.getProduit());
        historique.setDepartement(departement);
        historique.setUtilisateur(validateur);
        historique.setTypeMouvement(type);
        historique.setQuantite(detail.getQuantite());
        historique.setAncienneQuantite(ancienneQuantite);
        historique.setNouvelleQuantite(nouvelleQuantite);
        historique.setMotif("Validation du mouvement " + mouvement.getReference());
        historiqueRepository.save(historique);
    }

    private void verifierValidateur(Utilisateur validateur) {
        String role = validateur == null || validateur.getRole() == null
                || validateur.getRole().getLibelle() == null
                ? ""
                : validateur.getRole().getLibelle().trim().toUpperCase(java.util.Locale.ROOT);
        if (!List.of("ADMIN", "ADMINISTRATEUR", "GESTIONNAIRE").contains(role)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Seul un administrateur ou un gestionnaire peut valider un mouvement.");
        }
    }

    private record StockKey(Integer produitId, Integer departementId) {
    }
}
