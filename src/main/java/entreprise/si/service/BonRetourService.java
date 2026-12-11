package entreprise.si.service;

import entreprise.si.dto.BonRetourForm;
import entreprise.si.model.BonLivraison;
import entreprise.si.model.BonReception;
import entreprise.si.model.BonRetour;
import entreprise.si.model.Departement;
import entreprise.si.model.DetailBonLivraison;
import entreprise.si.model.DetailBonReception;
import entreprise.si.model.DetailBonRetour;
import entreprise.si.model.DetailMouvement;
import entreprise.si.model.Historique;
import entreprise.si.model.Mouvement;
import entreprise.si.model.Stock;
import entreprise.si.model.Utilisateur;
import entreprise.si.repository.BonLivraisonRepository;
import entreprise.si.repository.BonCommandeRepository;
import entreprise.si.repository.BonReceptionRepository;
import entreprise.si.repository.BonRetourRepository;
import entreprise.si.repository.DetailMouvementRepository;
import entreprise.si.repository.HistoriqueRepository;
import entreprise.si.repository.MouvementRepository;
import entreprise.si.repository.StockRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BonRetourService {

    private static final List<String> STATUTS_RECEPTION_AVEC_STOCK =
            List.of("CONFORME", "PARTIELLEMENT_CONFORME");
    private static final List<String> STATUTS_RECEPTION_RETOUR_IMMEDIAT =
            List.of("PARTIELLEMENT_CONFORME", "NON_CONFORME");

    private final BonRetourRepository bonRetourRepository;
    private final BonLivraisonRepository bonLivraisonRepository;
    private final BonCommandeRepository bonCommandeRepository;
    private final BonReceptionRepository bonReceptionRepository;
    private final MouvementRepository mouvementRepository;
    private final DetailMouvementRepository detailMouvementRepository;
    private final StockRepository stockRepository;
    private final HistoriqueRepository historiqueRepository;
    private final MouvementService mouvementService;
    private final NotificationRetourService notificationRetourService;
    private final BonCommandeService bonCommandeService;

    public BonRetourService(BonRetourRepository bonRetourRepository,
                            BonLivraisonRepository bonLivraisonRepository,
                            BonCommandeRepository bonCommandeRepository,
                            BonReceptionRepository bonReceptionRepository,
                            MouvementRepository mouvementRepository,
                            DetailMouvementRepository detailMouvementRepository,
                            StockRepository stockRepository,
                            HistoriqueRepository historiqueRepository,
                            MouvementService mouvementService,
                            NotificationRetourService notificationRetourService,
                            BonCommandeService bonCommandeService) {
        this.bonRetourRepository = bonRetourRepository;
        this.bonLivraisonRepository = bonLivraisonRepository;
        this.bonCommandeRepository = bonCommandeRepository;
        this.bonReceptionRepository = bonReceptionRepository;
        this.mouvementRepository = mouvementRepository;
        this.detailMouvementRepository = detailMouvementRepository;
        this.stockRepository = stockRepository;
        this.historiqueRepository = historiqueRepository;
        this.mouvementService = mouvementService;
        this.notificationRetourService = notificationRetourService;
        this.bonCommandeService = bonCommandeService;
    }

    @Transactional(readOnly = true)
    public List<BonRetour> findAll() {
        return bonRetourRepository.findAllComplets();
    }

    @Transactional(readOnly = true)
    public Optional<BonRetour> findById(Long id) {
        return bonRetourRepository.findCompletById(id);
    }

    @Transactional(readOnly = true)
    public BonRetourFormulaire preparerFormulaire(BonRetourForm form) {
        if (form == null) {
            throw new IllegalArgumentException("Formulaire de retour requis.");
        }
        BonRetour existant = null;
        if (form.getId() != null) {
            existant = bonRetourRepository.findCompletById(form.getId())
                    .orElseThrow(() -> new IllegalArgumentException("Bon de retour introuvable."));
            verifierBrouillon(existant);
            if (form.getBonLivraisonId() != null
                    && !form.getBonLivraisonId().equals(existant.getBonLivraison().getId())) {
                throw new IllegalArgumentException("Le bon de livraison ne peut pas être modifié.");
            }
            form.setBonLivraisonId(existant.getBonLivraison().getId());
            form.setBonReceptionId(existant.getBonReception() == null
                    ? null : existant.getBonReception().getId());
        }

        BonLivraison livraison = chargerLivraison(form.getBonLivraisonId());
        verifierLivraisonLivree(livraison);
        BonReception reception = chargerReceptionSource(livraison, form.getBonReceptionId());
        boolean auControleReception = form.getBonReceptionId() != null;
        Map<Integer, DetailBonLivraison> lignesLivraison = lignesLivraisonParProduit(livraison);
        Map<Integer, DetailBonReception> lignesReception = lignesReceptionParProduit(reception);
        TotauxRetournes totaux = calculerTotaux(livraison.getId(),
                existant == null ? null : existant.getId());
        Map<Integer, BigDecimal> quantitesExistantes = existant == null
                ? Map.of() : quantitesRetourExistantes(existant);
        Map<Integer, BonRetourForm.Ligne> lignesSaisies = lireLignesForm(form.getLignes());

        List<BonRetourForm.Ligne> lignesForm = new ArrayList<>();
        for (Map.Entry<Integer, DetailBonLivraison> entry : lignesLivraison.entrySet()) {
            Integer produitId = entry.getKey();
            DetailBonLivraison detailLivraison = entry.getValue();
            BigDecimal quantiteLivree = detailLivraison.getQuantiteLivree();
            BigDecimal quantiteRecue = quantiteRecue(lignesReception.get(produitId));
            BigDecimal dejaRetournee = totaux.toutes().getOrDefault(produitId, BigDecimal.ZERO);
            BigDecimal disponible = quantiteRetourPossible(
                    auControleReception, produitId, quantiteLivree, quantiteRecue, totaux);

            BonRetourForm.Ligne ligne = new BonRetourForm.Ligne();
            ligne.setProduitId(produitId);
            ligne.setProduit(detailLivraison.getProduit().getLibelle());
            ligne.setQuantiteLivree(quantiteLivree);
            ligne.setQuantiteRecue(quantiteRecue);
            ligne.setQuantiteDejaRetournee(dejaRetournee);
            ligne.setQuantiteDisponible(disponible);
            BonRetourForm.Ligne saisie = lignesSaisies.get(produitId);
            ligne.setQuantiteRetournee(saisie != null ? saisie.getQuantiteRetournee()
                    : quantitesExistantes.getOrDefault(produitId,
                    auControleReception ? disponible : BigDecimal.ZERO));
            ligne.setMotifDetail(saisie != null ? saisie.getMotifDetail()
                    : motifDetailExistant(existant, produitId));
            lignesForm.add(ligne);
        }
        form.setLignes(lignesForm);
        form.setBonLivraisonId(livraison.getId());
        if (form.getDateRetour() == null) {
            form.setDateRetour(LocalDate.now());
        }
        return new BonRetourFormulaire(form, livraison, reception);
    }

    @Transactional
    public BonRetour creerDepuisLivraisonOuReception(
            Long bonLivraisonId,
            Long bonReceptionId,
            BonRetourForm form,
            Utilisateur utilisateur) {
        if (form == null || form.getId() != null) {
            throw new IllegalArgumentException("Un nouveau formulaire de retour est requis.");
        }
        form.setBonLivraisonId(bonLivraisonId);
        form.setBonReceptionId(bonReceptionId);
        return enregistrer(form, utilisateur);
    }

    @Transactional
    public BonRetour enregistrer(BonRetourForm form, Utilisateur utilisateur) {
        if (form == null || form.getBonLivraisonId() == null) {
            throw new IllegalArgumentException("Bon de livraison requis.");
        }
        bonLivraisonRepository.findByIdForUpdate(form.getBonLivraisonId())
                .orElseThrow(() -> new IllegalArgumentException("Bon de livraison introuvable."));
        BonLivraison livraison = chargerLivraison(form.getBonLivraisonId());
        verifierLivraisonLivree(livraison);
        BonReception reception = chargerReceptionSource(livraison, form.getBonReceptionId());
        boolean auControleReception = form.getBonReceptionId() != null;

        BonRetour retour;
        if (form.getId() == null) {
            retour = new BonRetour();
            retour.setBonLivraison(livraison);
            retour.setBonReception(auControleReception ? reception : null);
            retour.setUtilisateur(utilisateur);
        } else {
            bonRetourRepository.findByIdForUpdate(form.getId())
                    .orElseThrow(() -> new IllegalArgumentException("Bon de retour introuvable."));
            retour = bonRetourRepository.findCompletById(form.getId())
                    .orElseThrow(() -> new IllegalArgumentException("Bon de retour introuvable."));
            verifierBrouillon(retour);
            if (!retour.getBonLivraison().getId().equals(livraison.getId())
                    || !memeReception(retour.getBonReception(), auControleReception ? reception : null)) {
                throw new IllegalArgumentException("La livraison et la réception du retour ne peuvent pas être modifiées.");
            }
        }

        LocalDate dateRetour = form.getDateRetour() == null ? LocalDate.now() : form.getDateRetour();
        if (dateRetour.isBefore(livraison.getDateLivraison())
                || reception != null && dateRetour.isBefore(reception.getDateArrive())) {
            throw new IllegalArgumentException("La date de retour ne peut pas précéder la livraison ou la réception.");
        }
        Map<Integer, DetailBonLivraison> lignesLivraison = lignesLivraisonParProduit(livraison);
        Map<Integer, DetailBonReception> lignesReception = lignesReceptionParProduit(reception);
        TotauxRetournes totaux = calculerTotaux(livraison.getId(), retour.getId());
        Map<Integer, BonRetourForm.Ligne> saisies = lireLignesForm(form.getLignes());
        List<DetailBonRetour> details = creerDetailsRetour(
                retour, lignesLivraison, lignesReception, totaux, saisies,
                auControleReception);
        if (details.isEmpty()) {
            throw new IllegalArgumentException("Saisissez au moins une quantité à retourner supérieure à zéro.");
        }

        retour.setBonLivraison(livraison);
        retour.setBonReception(auControleReception ? reception : null);
        retour.setDateRetour(dateRetour);
        retour.setMotifGeneral(normaliser(form.getMotifGeneral()));
        retour.setStatut("BROUILLON");
        retour.getDetails().clear();
        retour.getDetails().addAll(details);
        return bonRetourRepository.save(retour);
    }

    @Transactional
    public BonRetour valider(Long id, Utilisateur utilisateur) {
        BonRetour lecture = bonRetourRepository.findCompletById(id)
                .orElseThrow(() -> new IllegalArgumentException("Bon de retour introuvable."));
        Long livraisonId = lecture.getBonLivraison().getId();
        Long commandeId = lecture.getBonLivraison().getBonCommande().getId();
        bonCommandeRepository.findByIdForUpdate(commandeId)
                .orElseThrow(() -> new IllegalArgumentException("Bon de commande introuvable."));
        bonLivraisonRepository.findByIdForUpdate(livraisonId)
                .orElseThrow(() -> new IllegalArgumentException("Bon de livraison introuvable."));
        bonRetourRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new IllegalArgumentException("Bon de retour introuvable."));
        BonRetour retour = bonRetourRepository.findCompletById(id)
                .orElseThrow(() -> new IllegalArgumentException("Bon de retour introuvable."));
        verifierBrouillon(retour);

        BonLivraison livraison = chargerLivraison(livraisonId);
        BonReception reception = chargerReceptionSource(
                livraison, retour.getBonReception() == null ? null : retour.getBonReception().getId());
        boolean auControleReception = retour.getBonReception() != null;
        verifierQuantitesAvantValidation(retour, livraison, reception, auControleReception);
        if (auControleReception) {
            enregistrerHistoriqueSansSortie(retour, livraison, utilisateur);
        } else {
            enregistrerSortieStock(retour, livraison, utilisateur);
        }
        retour.setStatut("VALIDE");
        BonRetour valide = bonRetourRepository.save(retour);
        bonCommandeService.actualiserStatutApresReceptionOuRetour(commandeId);
        return valide;
    }

    @Transactional
    public BonRetour envoyerEmail(Long id) {
        bonRetourRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new IllegalArgumentException("Bon de retour introuvable."));
        BonRetour retour = bonRetourRepository.findCompletById(id)
                .orElseThrow(() -> new IllegalArgumentException("Bon de retour introuvable."));
        if (!"VALIDE".equals(retour.getStatut())) {
            throw new IllegalStateException("Seul un bon de retour validé peut être envoyé au fournisseur.");
        }
        notificationRetourService.envoyer(retour);
        retour.setStatut("ENVOYE");
        return bonRetourRepository.save(retour);
    }

    @Transactional
    public BonRetour cloturer(Long id) {
        BonRetour retour = verrouillerRetour(id);
        if (!"ENVOYE".equals(retour.getStatut())) {
            throw new IllegalStateException("Seul un bon de retour envoyé peut être clôturé.");
        }
        retour.setStatut("CLOTURE");
        return bonRetourRepository.save(retour);
    }

    @Transactional
    public BonRetour annuler(Long id) {
        BonRetour lecture = bonRetourRepository.findCompletById(id)
                .orElseThrow(() -> new IllegalArgumentException("Bon de retour introuvable."));
        bonLivraisonRepository.findByIdForUpdate(lecture.getBonLivraison().getId())
                .orElseThrow(() -> new IllegalArgumentException("Bon de livraison introuvable."));
        BonRetour retour = verrouillerRetour(id);
        verifierBrouillon(retour);
        retour.setStatut("ANNULE");
        return bonRetourRepository.save(retour);
    }

    private List<DetailBonRetour> creerDetailsRetour(
            BonRetour retour,
            Map<Integer, DetailBonLivraison> lignesLivraison,
            Map<Integer, DetailBonReception> lignesReception,
            TotauxRetournes totaux,
            Map<Integer, BonRetourForm.Ligne> saisies,
            boolean auControleReception) {
        List<DetailBonRetour> details = new ArrayList<>();
        for (BonRetourForm.Ligne saisie : saisies.values()) {
            Integer produitId = saisie.getProduitId();
            DetailBonLivraison ligneLivraison = lignesLivraison.get(produitId);
            if (ligneLivraison == null) {
                throw new IllegalArgumentException("Un produit ne fait pas partie de cette livraison.");
            }
            BigDecimal quantite = saisie.getQuantiteRetournee() == null
                    ? BigDecimal.ZERO : saisie.getQuantiteRetournee();
            if (quantite.signum() < 0) {
                throw new IllegalArgumentException("La quantité retournée ne peut pas être négative.");
            }
            if (quantite.signum() == 0) {
                continue;
            }
            verifierQuantiteEntiere(quantite);
            BigDecimal dejaRetournee = totaux.toutes().getOrDefault(produitId, BigDecimal.ZERO);
            if (dejaRetournee.add(quantite).compareTo(ligneLivraison.getQuantiteLivree()) > 0) {
                throw new IllegalArgumentException("Le cumul retourné dépasse la quantité livrée pour "
                        + ligneLivraison.getProduit().getLibelle() + ".");
            }

            BigDecimal quantiteRecue = quantiteRecue(lignesReception.get(produitId));
            if (auControleReception) {
                BigDecimal anomalies = ligneLivraison.getQuantiteLivree().subtract(quantiteRecue);
                BigDecimal dejaRetourneeAuControle =
                        totaux.auControle().getOrDefault(produitId, BigDecimal.ZERO);
                if (dejaRetourneeAuControle.add(quantite).compareTo(anomalies) > 0) {
                    throw new IllegalArgumentException("La quantité retournée au contrôle dépasse les unités refusées pour "
                            + ligneLivraison.getProduit().getLibelle() + ".");
                }
            } else {
                BigDecimal dejaRetourneeApresStock =
                        totaux.apresStock().getOrDefault(produitId, BigDecimal.ZERO);
                if (dejaRetourneeApresStock.add(quantite).compareTo(quantiteRecue) > 0) {
                    throw new IllegalArgumentException("Le retour après réception dépasse la quantité entrée en stock pour "
                            + ligneLivraison.getProduit().getLibelle() + ".");
                }
            }

            DetailBonRetour detail = new DetailBonRetour();
            detail.setBonRetour(retour);
            detail.setProduit(ligneLivraison.getProduit());
            detail.setQuantiteRetournee(quantite);
            detail.setMotifDetail(normaliser(saisie.getMotifDetail()));
            details.add(detail);
        }
        if (lignesLivraison.isEmpty()) {
            throw new IllegalStateException("Le bon de livraison ne contient aucune ligne.");
        }
        return details;
    }

    private void verifierQuantitesAvantValidation(
            BonRetour retour,
            BonLivraison livraison,
            BonReception reception,
            boolean auControleReception) {
        if (retour.getDetails().isEmpty()) {
            throw new IllegalStateException("Un bon de retour doit contenir au moins une ligne.");
        }
        Map<Integer, DetailBonLivraison> lignesLivraison = lignesLivraisonParProduit(livraison);
        Map<Integer, DetailBonReception> lignesReception = lignesReceptionParProduit(reception);
        TotauxRetournes totaux = calculerTotaux(livraison.getId(), retour.getId());
        for (DetailBonRetour detail : retour.getDetails()) {
            Integer produitId = detail.getProduit().getId();
            DetailBonLivraison ligneLivraison = lignesLivraison.get(produitId);
            if (ligneLivraison == null || detail.getQuantiteRetournee() == null
                    || detail.getQuantiteRetournee().signum() <= 0) {
                throw new IllegalStateException("Chaque ligne doit avoir une quantité retournée positive.");
            }
            verifierQuantiteEntiere(detail.getQuantiteRetournee());
            if (totaux.toutes().getOrDefault(produitId, BigDecimal.ZERO)
                    .add(detail.getQuantiteRetournee()).compareTo(ligneLivraison.getQuantiteLivree()) > 0) {
                throw new IllegalStateException("Le cumul retourné dépasse la quantité livrée pour "
                        + ligneLivraison.getProduit().getLibelle() + ".");
            }
            BigDecimal quantiteRecue = quantiteRecue(lignesReception.get(produitId));
            if (auControleReception) {
                BigDecimal anomalies = ligneLivraison.getQuantiteLivree().subtract(quantiteRecue);
                if (totaux.auControle().getOrDefault(produitId, BigDecimal.ZERO)
                        .add(detail.getQuantiteRetournee()).compareTo(anomalies) > 0) {
                    throw new IllegalStateException("Le cumul retourné au contrôle dépasse les unités refusées.");
                }
            } else if (totaux.apresStock().getOrDefault(produitId, BigDecimal.ZERO)
                    .add(detail.getQuantiteRetournee()).compareTo(quantiteRecue) > 0) {
                throw new IllegalStateException("Le cumul retourné dépasse les quantités réceptionnées en stock.");
            }
        }
    }

    private void enregistrerSortieStock(BonRetour retour, BonLivraison livraison, Utilisateur utilisateur) {
        Departement departement = livraison.getBonCommande().getDepartement();
        if (departement == null) {
            throw new IllegalStateException("Le bon de commande n'a pas de département destinataire.");
        }
        Mouvement mouvement = new Mouvement();
        mouvement.setReference("RETOUR-FOURNISSEUR-" + retour.getId());
        mouvement.setType("SORTIE");
        mouvement.setMotif("RETOUR_FOURNISSEUR");
        mouvement.setDepartement(departement);
        mouvement.setUtilisateur(utilisateur);
        mouvement = mouvementRepository.save(mouvement);

        for (DetailBonRetour detail : retour.getDetails()) {
            DetailMouvement detailMouvement = new DetailMouvement();
            detailMouvement.setMouvement(mouvement);
            detailMouvement.setProduit(detail.getProduit());
            detailMouvement.setQuantite(detail.getQuantiteRetournee().intValueExact());
            detailMouvementRepository.save(detailMouvement);
        }
        mouvementService.valider(mouvement.getId(), utilisateur);
    }

    private void enregistrerHistoriqueSansSortie(
            BonRetour retour,
            BonLivraison livraison,
            Utilisateur utilisateur) {
        Departement departement = livraison.getBonCommande().getDepartement();
        if (departement == null) {
            throw new IllegalStateException("Le bon de commande n'a pas de département destinataire.");
        }
        List<DetailBonRetour> details = retour.getDetails().stream()
                .sorted(Comparator.comparing(detail -> detail.getProduit().getId()))
                .toList();
        for (DetailBonRetour detail : details) {
            Integer produitId = detail.getProduit().getId();
            Stock stock = stockRepository.findByProduitIdAndDepartementIdForUpdate(
                    produitId, departement.getId()).orElse(null);
            int quantiteStock = stock == null || stock.getQuantite() == null ? 0 : stock.getQuantite();

            Historique historique = new Historique();
            historique.setProduit(detail.getProduit());
            historique.setDepartement(departement);
            historique.setUtilisateur(utilisateur);
            historique.setTypeMouvement("RETOUR_FOURNISSEUR");
            historique.setQuantite(detail.getQuantiteRetournee().intValueExact());
            historique.setAncienneQuantite(quantiteStock);
            historique.setNouvelleQuantite(quantiteStock);
            historique.setMotif("Retour fournisseur au contrôle réception, bon de retour #"
                    + retour.getId() + " (bon de réception #"
                    + retour.getBonReception().getId() + ")");
            historiqueRepository.save(historique);
        }
    }

    private BigDecimal quantiteRetourPossible(
            boolean auControleReception,
            Integer produitId,
            BigDecimal quantiteLivree,
            BigDecimal quantiteRecue,
            TotauxRetournes totaux) {
        BigDecimal quantiteBranche;
        if (auControleReception) {
            BigDecimal nonConforme = quantiteLivree.subtract(quantiteRecue)
                    .subtract(totaux.auControle().getOrDefault(produitId, BigDecimal.ZERO));
            quantiteBranche = nonConforme.max(BigDecimal.ZERO);
        } else {
            quantiteBranche = quantiteRecue.subtract(
                    totaux.apresStock().getOrDefault(produitId, BigDecimal.ZERO)).max(BigDecimal.ZERO);
        }
        BigDecimal cumulRestant = quantiteLivree
                .subtract(totaux.toutes().getOrDefault(produitId, BigDecimal.ZERO))
                .max(BigDecimal.ZERO);
        return quantiteBranche.min(cumulRestant);
    }

    private TotauxRetournes calculerTotaux(Long bonLivraisonId, Long exclureId) {
        Map<Integer, BigDecimal> toutes = new HashMap<>();
        Map<Integer, BigDecimal> auControle = new HashMap<>();
        Map<Integer, BigDecimal> apresStock = new HashMap<>();
        for (BonRetour retour : bonRetourRepository.findByBonLivraisonIdComplets(bonLivraisonId)) {
            if (retour.getId().equals(exclureId) || "ANNULE".equals(retour.getStatut())) {
                continue;
            }
            Map<Integer, BigDecimal> cible = retour.getBonReception() == null ? apresStock : auControle;
            for (DetailBonRetour detail : retour.getDetails()) {
                Integer produitId = detail.getProduit().getId();
                toutes.merge(produitId, detail.getQuantiteRetournee(), BigDecimal::add);
                cible.merge(produitId, detail.getQuantiteRetournee(), BigDecimal::add);
            }
        }
        return new TotauxRetournes(toutes, auControle, apresStock);
    }

    private Map<Integer, BigDecimal> quantitesRetourExistantes(BonRetour retour) {
        Map<Integer, BigDecimal> quantites = new HashMap<>();
        for (DetailBonRetour detail : retour.getDetails()) {
            quantites.put(detail.getProduit().getId(), detail.getQuantiteRetournee());
        }
        return quantites;
    }

    private Map<Integer, DetailBonLivraison> lignesLivraisonParProduit(BonLivraison livraison) {
        Map<Integer, DetailBonLivraison> lignes = new HashMap<>();
        for (DetailBonLivraison detail : livraison.getDetails()) {
            if (lignes.putIfAbsent(detail.getProduit().getId(), detail) != null) {
                throw new IllegalStateException("Un produit apparaît plusieurs fois sur le bon de livraison.");
            }
        }
        return lignes;
    }

    private Map<Integer, DetailBonReception> lignesReceptionParProduit(BonReception reception) {
        Map<Integer, DetailBonReception> lignes = new HashMap<>();
        if (reception == null) {
            return lignes;
        }
        for (DetailBonReception detail : reception.getDetails()) {
            if (lignes.putIfAbsent(detail.getProduit().getId(), detail) != null) {
                throw new IllegalStateException("Un produit apparaît plusieurs fois sur le bon de réception.");
            }
        }
        return lignes;
    }

    private Map<Integer, BonRetourForm.Ligne> lireLignesForm(List<BonRetourForm.Ligne> lignes) {
        Map<Integer, BonRetourForm.Ligne> saisies = new HashMap<>();
        if (lignes == null) {
            return saisies;
        }
        Set<Integer> produitsVus = new HashSet<>();
        for (BonRetourForm.Ligne ligne : lignes) {
            if (ligne == null || ligne.getProduitId() == null || !produitsVus.add(ligne.getProduitId())) {
                throw new IllegalArgumentException("Chaque produit doit apparaître une seule fois dans le retour.");
            }
            saisies.put(ligne.getProduitId(), ligne);
        }
        return saisies;
    }

    private BonReception chargerReceptionSource(BonLivraison livraison, Long bonReceptionId) {
        if (bonReceptionId != null) {
            BonReception reception = bonReceptionRepository.findCompletById(bonReceptionId)
                    .orElseThrow(() -> new IllegalArgumentException("Bon de réception introuvable."));
            if (!livraison.getId().equals(reception.getBonLivraison().getId())) {
                throw new IllegalArgumentException("Le bon de réception ne correspond pas à cette livraison.");
            }
            if (!STATUTS_RECEPTION_RETOUR_IMMEDIAT.contains(reception.getStatut())) {
                throw new IllegalStateException(
                        "Un retour au contrôle réception exige une réception partiellement ou non conforme.");
            }
            return reception;
        }

        BonReception receptionAvecStock = bonReceptionRepository
                .findFirstByBonLivraisonIdAndStatutIn(livraison.getId(), STATUTS_RECEPTION_AVEC_STOCK)
                .flatMap(reception -> bonReceptionRepository.findCompletById(reception.getId()))
                .orElseThrow(() -> new IllegalStateException(
                        "Un retour après stock exige une réception validée avec des quantités conformes."));
        if (receptionAvecStock.getDetails().stream()
                .noneMatch(detail -> detail.getQuantiteRecu() != null && detail.getQuantiteRecu().signum() > 0)) {
            throw new IllegalStateException("Aucune quantité de cette livraison n'est entrée en stock.");
        }
        return receptionAvecStock;
    }

    private BonRetour verrouillerRetour(Long id) {
        bonRetourRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new IllegalArgumentException("Bon de retour introuvable."));
        return bonRetourRepository.findCompletById(id)
                .orElseThrow(() -> new IllegalArgumentException("Bon de retour introuvable."));
    }

    private BonLivraison chargerLivraison(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Bon de livraison requis.");
        }
        return bonLivraisonRepository.findCompletById(id)
                .orElseThrow(() -> new IllegalArgumentException("Bon de livraison introuvable."));
    }

    private void verifierLivraisonLivree(BonLivraison livraison) {
        if (!"VALIDE".equals(livraison.getStatut())) {
            throw new IllegalStateException("Seul un bon de livraison validé peut faire l'objet d'un retour.");
        }
        if (livraison.getDetails().isEmpty()) {
            throw new IllegalStateException("Le bon de livraison ne contient aucune ligne.");
        }
    }

    private BigDecimal quantiteRecue(DetailBonReception detail) {
        return detail == null || detail.getQuantiteRecu() == null
                ? BigDecimal.ZERO : detail.getQuantiteRecu();
    }

    private String motifDetailExistant(BonRetour retour, Integer produitId) {
        if (retour == null) {
            return null;
        }
        return retour.getDetails().stream()
                .filter(detail -> detail.getProduit() != null
                        && produitId.equals(detail.getProduit().getId()))
                .map(DetailBonRetour::getMotifDetail)
                .filter(java.util.Objects::nonNull)
                .findFirst()
                .orElse(null);
    }

    private boolean memeReception(BonReception existante, BonReception demandee) {
        Long idExistante = existante == null ? null : existante.getId();
        Long idDemandee = demandee == null ? null : demandee.getId();
        return java.util.Objects.equals(idExistante, idDemandee);
    }

    private String normaliser(String valeur) {
        return valeur == null || valeur.isBlank() ? null : valeur.trim();
    }

    private void verifierBrouillon(BonRetour retour) {
        if (!"BROUILLON".equals(retour.getStatut())) {
            throw new IllegalStateException("Seul un bon de retour brouillon peut être modifié.");
        }
    }

    private void verifierQuantiteEntiere(BigDecimal quantite) {
        if (quantite == null || quantite.stripTrailingZeros().scale() > 0
                || quantite.compareTo(BigDecimal.valueOf(Integer.MAX_VALUE)) > 0) {
            throw new IllegalArgumentException(
                    "Les quantités retournées doivent être des nombres entiers pour la mise à jour du stock.");
        }
    }

    public record BonRetourFormulaire(
            BonRetourForm form,
            BonLivraison livraison,
            BonReception reception) {
    }

    private record TotauxRetournes(
            Map<Integer, BigDecimal> toutes,
            Map<Integer, BigDecimal> auControle,
            Map<Integer, BigDecimal> apresStock) {
    }
}
