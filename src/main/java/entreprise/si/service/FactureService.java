package entreprise.si.service;

import entreprise.si.model.BonCommande;
import entreprise.si.model.BonLivraison;
import entreprise.si.model.BonReception;
import entreprise.si.model.BonRetour;
import entreprise.si.model.DetailBonCommande;
import entreprise.si.model.DetailBonLivraison;
import entreprise.si.model.DetailBonReception;
import entreprise.si.model.DetailFacture;
import entreprise.si.model.Facture;
import entreprise.si.model.Historique;
import entreprise.si.model.Produit;
import entreprise.si.model.Utilisateur;
import entreprise.si.repository.BonCommandeRepository;
import entreprise.si.repository.BonLivraisonRepository;
import entreprise.si.repository.BonReceptionRepository;
import entreprise.si.repository.BonRetourRepository;
import entreprise.si.repository.FactureRepository;
import entreprise.si.repository.HistoriqueRepository;
import entreprise.si.repository.ProduitRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FactureService {

    private static final List<String> STATUTS_RECEPTIONS_VALIDES = List.of("CONFORME", "PARTIELLEMENT_CONFORME");
    private static final List<String> STATUTS_RETOURS_VALIDES = List.of("VALIDE", "ENVOYE", "CLOTURE");

    private final FactureRepository factureRepository;
    private final BonLivraisonRepository bonLivraisonRepository;
    private final BonReceptionRepository bonReceptionRepository;
    private final BonRetourRepository bonRetourRepository;
    private final HistoriqueRepository historiqueRepository;
    private final ProduitRepository produitRepository;
    private final BonCommandeRepository bonCommandeRepository;

    public FactureService(FactureRepository factureRepository,
                          BonLivraisonRepository bonLivraisonRepository,
                          BonReceptionRepository bonReceptionRepository,
                          BonRetourRepository bonRetourRepository,
                          HistoriqueRepository historiqueRepository,
                          ProduitRepository produitRepository,
                          BonCommandeRepository bonCommandeRepository) {
        this.factureRepository = factureRepository;
        this.bonLivraisonRepository = bonLivraisonRepository;
        this.bonReceptionRepository = bonReceptionRepository;
        this.bonRetourRepository = bonRetourRepository;
        this.historiqueRepository = historiqueRepository;
        this.produitRepository = produitRepository;
        this.bonCommandeRepository = bonCommandeRepository;
    }

    @Transactional(readOnly = true)
    public List<Facture> findAll() {
        return factureRepository.findAllComplet();
    }

    @Transactional(readOnly = true)
    public Optional<Facture> findById(Long id) {
        return factureRepository.findCompletById(id);
    }

    @Transactional(readOnly = true)
    public Optional<Facture> findByBonReceptionId(Long bonReceptionId) {
        return factureRepository.findCompletByBonReceptionId(bonReceptionId);
    }

    public static class LigneFactureInput {
        private Integer produitId;
        private BigDecimal quantiteFacturee;
        private BigDecimal prixUnitaire;

        public Integer getProduitId() { return produitId; }
        public void setProduitId(Integer produitId) { this.produitId = produitId; }
        public BigDecimal getQuantiteFacturee() { return quantiteFacturee; }
        public void setQuantiteFacturee(BigDecimal quantiteFacturee) { this.quantiteFacturee = quantiteFacturee; }
        public BigDecimal getPrixUnitaire() { return prixUnitaire; }
        public void setPrixUnitaire(BigDecimal prixUnitaire) { this.prixUnitaire = prixUnitaire; }
    }

    public static class CreateFactureRequest {
        private Long bonLivraisonId;
        private LocalDate dateFacture;
        private LocalDate dateEcheance;
        private String observation;
        private List<LigneFactureInput> lignes = new ArrayList<>();

        public Long getBonLivraisonId() { return bonLivraisonId; }
        public void setBonLivraisonId(Long bonLivraisonId) { this.bonLivraisonId = bonLivraisonId; }
        public LocalDate getDateFacture() { return dateFacture; }
        public void setDateFacture(LocalDate dateFacture) { this.dateFacture = dateFacture; }
        public LocalDate getDateEcheance() { return dateEcheance; }
        public void setDateEcheance(LocalDate dateEcheance) { this.dateEcheance = dateEcheance; }
        public String getObservation() { return observation; }
        public void setObservation(String observation) { this.observation = observation; }
        public List<LigneFactureInput> getLignes() { return lignes; }
        public void setLignes(List<LigneFactureInput> lignes) { this.lignes = lignes; }
    }

    @Transactional(readOnly = true)
    public BonLivraison chargerBonLivraisonPourFacture(Long bonLivraisonId) {
        if (bonLivraisonId == null) {
            throw new IllegalArgumentException("Bon de livraison requis.");
        }
        BonLivraison bl = bonLivraisonRepository.findCompletById(bonLivraisonId)
                .orElseThrow(() -> new IllegalArgumentException("Bon de livraison introuvable."));
        if (!"VALIDE".equals(bl.getStatut())) {
            throw new IllegalStateException("Seul un bon de livraison validé peut être facturé.");
        }
        return bl;
    }

    public record PreparationNouvelleFacture(BonLivraison bonLivraison, List<LigneFactureInput> lignesInitiales) {}

    @Transactional(readOnly = true)
    public PreparationNouvelleFacture preparerNouvelleFacture(Long bonLivraisonId) {
        BonLivraison bl = chargerBonLivraisonPourFacture(bonLivraisonId);
        BonCommande bc = bonCommandeRepository.findCompletById(bl.getBonCommande().getId())
                .orElseThrow(() -> new IllegalStateException("Bon de commande introuvable."));
        List<LigneFactureInput> lignes = new ArrayList<>();
        Map<Integer, BigDecimal> quantitesDisponibles = quantitesNettesRecues(bl.getId());
        Map<Integer, BigDecimal> dejaFacturees = quantitesFacturees(bl.getId(), null);
        for (DetailBonCommande dbc : bc.getDetails()) {
            BigDecimal quantiteRestante = quantitesDisponibles
                    .getOrDefault(dbc.getProduit().getId(), BigDecimal.ZERO)
                    .subtract(dejaFacturees.getOrDefault(dbc.getProduit().getId(), BigDecimal.ZERO));
            if (quantiteRestante.signum() <= 0) {
                continue;
            }
            LigneFactureInput l = new LigneFactureInput();
            l.setProduitId(dbc.getProduit().getId());
            l.setQuantiteFacturee(quantiteRestante);
            l.setPrixUnitaire(dbc.getPrixUnitaire());
            lignes.add(l);
        }
        if (lignes.isEmpty()) {
            throw new IllegalStateException("Toutes les quantités réceptionnées sont déjà facturées.");
        }
        return new PreparationNouvelleFacture(bl, lignes);
    }

    private String genererReference() {
        // simple ref: FAC-YYYYMMDD-<timestamp millis suffix>
        return "FAC-" + java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd").format(LocalDate.now())
                + "-" + String.valueOf(System.currentTimeMillis()).substring(7);
    }

    @Transactional
    public Facture creer(CreateFactureRequest req, Utilisateur utilisateur) {
        if (req == null || req.getBonLivraisonId() == null) {
            throw new IllegalArgumentException("Bon de livraison requis.");
        }
        BonLivraison bl = chargerBonLivraisonPourFacture(req.getBonLivraisonId());
        BonCommande bc = bl.getBonCommande();
        if (bc == null) {
            throw new IllegalStateException("Le bon de livraison n'est lié à aucun bon de commande.");
        }

        List<BonReception> receptionsValides = bonReceptionRepository
                .findByBonLivraisonIdAndStatutIn(bl.getId(), STATUTS_RECEPTIONS_VALIDES);
        if (receptionsValides.isEmpty()) {
            throw new IllegalStateException("Aucun bon de réception conforme ou partiellement conforme n'existe pour ce bon de livraison.");
        }

        Map<Integer, BigDecimal> recuParProduit = quantitesNettesRecues(bl.getId());
        Map<Integer, BigDecimal> dejaFacturees = quantitesFacturees(bl.getId(), null);

        // build map of commande details by product
        Map<Integer, DetailBonCommande> cmdParProduit = new HashMap<>();
        for (DetailBonCommande dbc : bc.getDetails()) {
            if (cmdParProduit.putIfAbsent(dbc.getProduit().getId(), dbc) != null) {
                throw new IllegalStateException("Un produit apparaît plusieurs fois sur le bon de commande.");
            }
        }

        if (req.getLignes() == null || req.getLignes().isEmpty()) {
            throw new IllegalArgumentException("Au moins une ligne de facture est requise.");
        }

        Facture facture = new Facture();
        facture.setReference(genererReference());
        facture.setBonCommande(bc);
        facture.setBonLivraison(bl);
        facture.setFournisseur(bc.getFournisseur());
        facture.setUtilisateur(utilisateur);
        facture.setDateFacture(req.getDateFacture() == null ? LocalDate.now() : req.getDateFacture());
        facture.setDateEcheance(req.getDateEcheance());
        facture.setObservation(req.getObservation());
        facture.setStatut("BROUILLON");

        BigDecimal montantHt = BigDecimal.ZERO;
        boolean ecartDetecte = false;
        Map<Integer, BigDecimal> quantitesDansFacture = new HashMap<>();

        for (LigneFactureInput ligne : req.getLignes()) {
            if (ligne.getProduitId() == null || ligne.getQuantiteFacturee() == null || ligne.getPrixUnitaire() == null) {
                throw new IllegalArgumentException("Ligne de facture invalide.");
            }
            if (ligne.getQuantiteFacturee().signum() <= 0) {
                throw new IllegalArgumentException("La quantité facturée doit être > 0.");
            }
            DetailBonCommande dbc = cmdParProduit.get(ligne.getProduitId());
            if (dbc == null) {
                throw new IllegalArgumentException("Le produit " + ligne.getProduitId() + " ne fait pas partie du bon de commande.");
            }
            BigDecimal recu = recuParProduit.getOrDefault(ligne.getProduitId(), BigDecimal.ZERO);
            BigDecimal quantiteFacturee = dejaFacturees
                    .getOrDefault(ligne.getProduitId(), BigDecimal.ZERO)
                    .add(quantitesDansFacture.getOrDefault(ligne.getProduitId(), BigDecimal.ZERO))
                    .add(ligne.getQuantiteFacturee());
            if (quantiteFacturee.compareTo(recu) > 0) {
                throw new IllegalArgumentException("La quantité facturée cumulée dépasse la quantité reçue nette pour le produit id="
                        + ligne.getProduitId());
            }
            if (dbc.getPrixUnitaire().compareTo(ligne.getPrixUnitaire()) != 0) {
                ecartDetecte = true;
            }

            DetailFacture df = new DetailFacture();
            df.setFacture(facture);
            Produit p = produitRepository.findById(ligne.getProduitId())
                    .orElseThrow(() -> new IllegalArgumentException("Produit introuvable: " + ligne.getProduitId()));
            df.setProduit(p);
            df.setQuantiteFacturee(ligne.getQuantiteFacturee());
            df.setPrixUnitaire(ligne.getPrixUnitaire());
            facture.getDetails().add(df);
            montantHt = montantHt.add(ligne.getQuantiteFacturee().multiply(ligne.getPrixUnitaire()));
            quantitesDansFacture.merge(ligne.getProduitId(), ligne.getQuantiteFacturee(), BigDecimal::add);
        }

        facture.setMontantHt(montantHt.setScale(2, RoundingMode.HALF_UP));
        facture.setTva(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        facture.setMontantTtc(facture.getMontantHt().add(facture.getTva()).setScale(2, RoundingMode.HALF_UP));

        if (ecartDetecte) {
            facture.setStatut("LITIGE");
        } else {
            facture.setStatut("BROUILLON");
        }

        return factureRepository.save(facture);
    }

    @Transactional
    public Optional<Facture> creerDepuisReception(Long receptionId, Utilisateur utilisateur) {
        BonReception reception = bonReceptionRepository.findCompletById(receptionId)
                .orElseThrow(() -> new IllegalArgumentException("Bon de réception introuvable."));
        if (!STATUTS_RECEPTIONS_VALIDES.contains(reception.getStatut())) {
            throw new IllegalStateException("La réception doit être validée avant sa facturation.");
        }
        Optional<Facture> existante = factureRepository.findCompletByBonReceptionId(receptionId);
        if (existante.isPresent()) {
            return existante;
        }

        BonLivraison livraison = reception.getBonLivraison();
        BonCommande commande = livraison.getBonCommande();
        Map<Integer, DetailBonCommande> detailsCommande = new HashMap<>();
        for (DetailBonCommande detail : commande.getDetails()) {
            if (detailsCommande.putIfAbsent(detail.getProduit().getId(), detail) != null) {
                throw new IllegalStateException("Un produit apparaît plusieurs fois sur le bon de commande.");
            }
        }

        Map<Integer, BigDecimal> quantitesNettes = quantitesNettesRecues(livraison.getId());
        Map<Integer, BigDecimal> quantitesFacturees = quantitesFacturees(livraison.getId(), null);
        Facture facture = new Facture();
        facture.setReference("FAC-RECEPTION-" + reception.getId());
        facture.setBonCommande(commande);
        facture.setBonLivraison(livraison);
        facture.setBonReception(reception);
        facture.setFournisseur(commande.getFournisseur());
        facture.setUtilisateur(utilisateur);
        facture.setDateFacture(LocalDate.now());
        facture.setStatut("BROUILLON");
        facture.setObservation("Facture générée automatiquement à partir du bon de réception #"
                + reception.getId() + ".");

        BigDecimal montantHt = BigDecimal.ZERO;
        for (DetailBonReception detailReception : reception.getDetails()) {
            Integer produitId = detailReception.getProduit().getId();
            BigDecimal quantiteRecue = detailReception.getQuantiteRecu();
            BigDecimal dejaFacturee = quantitesFacturees.getOrDefault(produitId, BigDecimal.ZERO);
            BigDecimal quantiteFacturable = quantitesNettes.getOrDefault(produitId, BigDecimal.ZERO)
                    .subtract(dejaFacturee).max(BigDecimal.ZERO)
                    .min(quantiteRecue == null ? BigDecimal.ZERO : quantiteRecue);
            if (quantiteFacturable.signum() <= 0) {
                continue;
            }
            DetailBonCommande detailCommande = detailsCommande.get(produitId);
            if (detailCommande == null) {
                throw new IllegalStateException("Un produit réceptionné ne fait pas partie du bon de commande.");
            }
            DetailFacture detailFacture = new DetailFacture();
            detailFacture.setFacture(facture);
            detailFacture.setProduit(detailReception.getProduit());
            detailFacture.setQuantiteFacturee(quantiteFacturable);
            detailFacture.setPrixUnitaire(detailCommande.getPrixUnitaire());
            facture.getDetails().add(detailFacture);
            montantHt = montantHt.add(quantiteFacturable.multiply(detailCommande.getPrixUnitaire()));
        }
        if (facture.getDetails().isEmpty()) {
            return Optional.empty();
        }

        facture.setMontantHt(montantHt.setScale(2, RoundingMode.HALF_UP));
        facture.setTva(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        facture.setMontantTtc(facture.getMontantHt().add(facture.getTva()).setScale(2, RoundingMode.HALF_UP));
        return Optional.of(factureRepository.save(facture));
    }

    @Transactional
    public Facture valider(Long id, Utilisateur utilisateur) {
        Facture facture = factureRepository.findCompletById(id)
                .orElseThrow(() -> new IllegalArgumentException("Facture introuvable."));
        if (!"BROUILLON".equals(facture.getStatut()) && !"LITIGE".equals(facture.getStatut())) {
            throw new IllegalStateException("Seule une facture brouillon ou en litige peut être validée.");
        }

        List<BonReception> receptionsValides = bonReceptionRepository
                .findByBonLivraisonIdAndStatutIn(facture.getBonLivraison().getId(), STATUTS_RECEPTIONS_VALIDES);
        if (receptionsValides.isEmpty()) {
            throw new IllegalStateException("Aucun bon de réception conforme ou partiellement conforme n'existe pour les quantités facturées.");
        }
        Map<Integer, BigDecimal> recuParProduit = quantitesNettesRecues(facture.getBonLivraison().getId());
        Map<Integer, BigDecimal> dejaFacturees = quantitesFacturees(
                facture.getBonLivraison().getId(), facture.getId());
        Map<Integer, BigDecimal> quantitesDansFacture = new HashMap<>();
        for (DetailFacture df : facture.getDetails()) {
            BigDecimal recu = recuParProduit.getOrDefault(df.getProduit().getId(), BigDecimal.ZERO);
            BigDecimal quantiteFacturee = dejaFacturees
                    .getOrDefault(df.getProduit().getId(), BigDecimal.ZERO)
                    .add(quantitesDansFacture.getOrDefault(df.getProduit().getId(), BigDecimal.ZERO))
                    .add(df.getQuantiteFacturee());
            if (quantiteFacturee.compareTo(recu) > 0) {
                throw new IllegalStateException("La quantité facturée cumulée dépasse la quantité reçue nette pour le produit "
                        + df.getProduit().getLibelle());
            }
            quantitesDansFacture.merge(df.getProduit().getId(), df.getQuantiteFacturee(), BigDecimal::add);
        }

        facture.setStatut("VALIDEE");
        Facture saved = factureRepository.save(facture);
        // traceability Historique
        Historique h = new Historique();
        h.setProduit(facture.getDetails().isEmpty() ? null : facture.getDetails().get(0).getProduit());
        // If Historique requires non-null produit/departement per model, this is problematic. But better to log per facture: maybe create one historique entry with motif? Or skip. Let us check Historique model: produit and departement are optional? No, in model: @ManyToOne optional=false for produit and departement. So we cannot save without them. That's awkward for a facture event. But the request says "traçabilité Historique". Maybe log a generic entry? Or perhaps better to store in observation/log; but follow request literally. Alternative: pick first detail's product and facture's bonCommande departement.
        if (!facture.getDetails().isEmpty() && facture.getBonCommande() != null && facture.getBonCommande().getDepartement() != null) {
            h.setProduit(facture.getDetails().get(0).getProduit());
            h.setDepartement(facture.getBonCommande().getDepartement());
            h.setUtilisateur(utilisateur);
            h.setTypeMouvement("FACTURE_VALIDEE");
            h.setQuantite(0);
            h.setMotif("Validation facture " + facture.getReference());
            historiqueRepository.save(h);
        }
        return saved;
    }

    @Transactional
    public Facture marquerPayee(Long id, Utilisateur utilisateur) {
        Facture facture = factureRepository.findCompletById(id)
                .orElseThrow(() -> new IllegalArgumentException("Facture introuvable."));
        if (!"VALIDEE".equals(facture.getStatut())) {
            throw new IllegalStateException("Seule une facture validée peut être marquée payée.");
        }
        facture.setStatut("PAYEE");
        Facture saved = factureRepository.save(facture);
        if (!facture.getDetails().isEmpty() && facture.getBonCommande() != null && facture.getBonCommande().getDepartement() != null) {
            Historique h = new Historique();
            h.setProduit(facture.getDetails().get(0).getProduit());
            h.setDepartement(facture.getBonCommande().getDepartement());
            h.setUtilisateur(utilisateur);
            h.setTypeMouvement("FACTURE_PAYEE");
            h.setQuantite(0);
            h.setMotif("Paiement facture " + facture.getReference());
            historiqueRepository.save(h);
        }
        return saved;
    }

    private Map<Integer, BigDecimal> quantitesNettesRecues(Long bonLivraisonId) {
        Map<Integer, BigDecimal> quantites = new HashMap<>();
        for (BonReception reception : bonReceptionRepository
                .findByBonLivraisonIdAndStatutIn(bonLivraisonId, STATUTS_RECEPTIONS_VALIDES)) {
            for (DetailBonReception detail : reception.getDetails()) {
                quantites.merge(detail.getProduit().getId(),
                        detail.getQuantiteRecu() == null ? BigDecimal.ZERO : detail.getQuantiteRecu(),
                        BigDecimal::add);
            }
        }
        for (BonRetour retour : bonRetourRepository.findByBonLivraisonIdComplets(bonLivraisonId)) {
            if (!STATUTS_RETOURS_VALIDES.contains(retour.getStatut()) || retour.getBonReception() != null) {
                continue;
            }
            for (var detail : retour.getDetails()) {
                quantites.merge(detail.getProduit().getId(), detail.getQuantiteRetournee().negate(), BigDecimal::add);
            }
        }
        quantites.replaceAll((produitId, quantite) -> quantite.max(BigDecimal.ZERO));
        return quantites;
    }

    private Map<Integer, BigDecimal> quantitesFacturees(Long bonLivraisonId, Long factureExclueId) {
        Map<Integer, BigDecimal> quantites = new HashMap<>();
        for (Facture facture : factureRepository.findByBonLivraisonIdComplets(bonLivraisonId)) {
            if (facture.getId() != null && facture.getId().equals(factureExclueId)) {
                continue;
            }
            for (DetailFacture detail : facture.getDetails()) {
                quantites.merge(detail.getProduit().getId(), detail.getQuantiteFacturee(), BigDecimal::add);
            }
        }
        return quantites;
    }
}
