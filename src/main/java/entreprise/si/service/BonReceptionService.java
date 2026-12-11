package entreprise.si.service;

import entreprise.si.dto.BonReceptionForm;
import entreprise.si.model.BonLivraison;
import entreprise.si.model.BonReception;
import entreprise.si.model.DetailBonLivraison;
import entreprise.si.model.DetailBonReception;
import entreprise.si.model.DetailMouvement;
import entreprise.si.model.Departement;
import entreprise.si.model.Mouvement;
import entreprise.si.model.Utilisateur;
import entreprise.si.repository.BonLivraisonRepository;
import entreprise.si.repository.BonCommandeRepository;
import entreprise.si.repository.BonReceptionRepository;
import entreprise.si.repository.DetailMouvementRepository;
import entreprise.si.repository.MouvementRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BonReceptionService {

    private static final List<String> STATUTS_RECEPTION_ACTIVE =
            List.of("BROUILLON", "VALIDE", "CONFORME", "PARTIELLEMENT_CONFORME", "NON_CONFORME");

    private final BonReceptionRepository bonReceptionRepository;
    private final BonLivraisonRepository bonLivraisonRepository;
    private final BonCommandeRepository bonCommandeRepository;
    private final MouvementRepository mouvementRepository;
    private final DetailMouvementRepository detailMouvementRepository;
    private final MouvementService mouvementService;
    private final FactureService factureService;
    private final BonCommandeService bonCommandeService;

    public BonReceptionService(BonReceptionRepository bonReceptionRepository,
                               BonLivraisonRepository bonLivraisonRepository,
                               BonCommandeRepository bonCommandeRepository,
                               MouvementRepository mouvementRepository,
                               DetailMouvementRepository detailMouvementRepository,
                               MouvementService mouvementService,
                               FactureService factureService,
                               BonCommandeService bonCommandeService) {
        this.bonReceptionRepository = bonReceptionRepository;
        this.bonLivraisonRepository = bonLivraisonRepository;
        this.bonCommandeRepository = bonCommandeRepository;
        this.mouvementRepository = mouvementRepository;
        this.detailMouvementRepository = detailMouvementRepository;
        this.mouvementService = mouvementService;
        this.factureService = factureService;
        this.bonCommandeService = bonCommandeService;
    }

    @Transactional(readOnly = true)
    public List<BonReception> findAll() {
        return bonReceptionRepository.findAllComplets();
    }

    @Transactional(readOnly = true)
    public Optional<BonReception> findById(Long id) {
        return bonReceptionRepository.findCompletById(id);
    }

    @Transactional(readOnly = true)
    public Optional<BonReception> trouverReceptionActive(Long bonLivraisonId) {
        return bonReceptionRepository.findFirstByBonLivraisonIdAndStatutIn(
                bonLivraisonId, STATUTS_RECEPTION_ACTIVE);
    }

    @Transactional(readOnly = true)
    public BonReceptionFormulaire preparerFormulaire(BonReceptionForm form) {
        BonLivraison livraison;
        BonReception existant = null;
        if (form.getId() == null) {
            livraison = chargerLivraison(form.getBonLivraisonId());
        } else {
            existant = bonReceptionRepository.findCompletById(form.getId())
                    .orElseThrow(() -> new IllegalArgumentException("Bon de réception introuvable."));
            if (!"BROUILLON".equals(existant.getStatut())) {
                throw new IllegalStateException("Seul un bon de réception brouillon peut être modifié.");
            }
            livraison = existant.getBonLivraison();
            if (form.getBonLivraisonId() != null
                    && !form.getBonLivraisonId().equals(livraison.getId())) {
                throw new IllegalArgumentException("Le bon de livraison ne peut pas être modifié.");
            }
            form.setBonLivraisonId(livraison.getId());
        }
        verifierLivraisonRecevable(livraison);
        Map<Integer, DetailBonReception> saisies = lireSaisies(form.getLignes());
        Map<Integer, DetailBonReception> detailsExistants = new HashMap<>();
        if (existant != null && (form.getLignes() == null || form.getLignes().isEmpty())) {
            for (DetailBonReception detail : existant.getDetails()) {
                detailsExistants.put(detail.getProduit().getId(), detail);
            }
        }

        List<BonReceptionForm.Ligne> lignes = new ArrayList<>();
        Set<Integer> produitsVus = new HashSet<>();
        for (DetailBonLivraison detailLivraison : livraison.getDetails()) {
            Integer produitId = detailLivraison.getProduit().getId();
            if (!produitsVus.add(produitId)) {
                throw new IllegalStateException(
                        "Un produit apparaît plusieurs fois sur le bon de livraison.");
            }
            DetailBonReception saisie = saisies.get(produitId);
            DetailBonReception ancienne = detailsExistants.get(produitId);
            BonReceptionForm.Ligne ligne = new BonReceptionForm.Ligne();
            ligne.setProduitId(produitId);
            ligne.setProduit(detailLivraison.getProduit().getLibelle());
            ligne.setQuantiteLivree(detailLivraison.getQuantiteLivree());
            ligne.setQuantiteDejaRecue(BigDecimal.ZERO);
            ligne.setQuantiteDisponible(detailLivraison.getQuantiteLivree());
            ligne.setQuantiteRecu(saisie != null ? saisie.getQuantiteRecu()
                    : ancienne == null ? BigDecimal.ZERO : ancienne.getQuantiteRecu());
            ligne.setMotifDetail(saisie != null ? saisie.getMotifDetail()
                    : ancienne == null ? null : ancienne.getMotifDetail());
            lignes.add(ligne);
        }
        form.setLignes(lignes);
        return new BonReceptionFormulaire(form, livraison);
    }

    @Transactional
    public BonReception enregistrer(BonReceptionForm form, Utilisateur utilisateur) {
        if (form == null || form.getBonLivraisonId() == null) {
            throw new IllegalArgumentException("Bon de livraison requis.");
        }
        bonLivraisonRepository.findByIdForUpdate(form.getBonLivraisonId())
                .orElseThrow(() -> new IllegalArgumentException("Bon de livraison introuvable."));
        BonLivraison livraison = chargerLivraison(form.getBonLivraisonId());
        verifierLivraisonRecevable(livraison);

        BonReception reception;
        if (form.getId() == null) {
            if (bonReceptionRepository.existsByBonLivraisonIdAndStatutIn(
                    livraison.getId(), STATUTS_RECEPTION_ACTIVE)) {
                throw new IllegalStateException("Une réception active existe déjà pour ce bon de livraison.");
            }
            reception = new BonReception();
            reception.setBonLivraison(livraison);
            reception.setFournisseur(livraison.getBonCommande().getFournisseur());
            reception.setUtilisateur(utilisateur);
        } else {
            bonReceptionRepository.findByIdForUpdate(form.getId())
                    .orElseThrow(() -> new IllegalArgumentException("Bon de réception introuvable."));
            reception = bonReceptionRepository.findCompletById(form.getId())
                    .orElseThrow(() -> new IllegalArgumentException("Bon de réception introuvable."));
            verifierBrouillon(reception);
            if (!reception.getBonLivraison().getId().equals(livraison.getId())) {
                throw new IllegalArgumentException("Le bon de livraison ne peut pas être modifié.");
            }
        }

        LocalDate dateArrive = form.getDateArrive() == null ? LocalDate.now() : form.getDateArrive();
        if (dateArrive.isBefore(livraison.getDateLivraison())) {
            throw new IllegalArgumentException("La date de réception ne peut pas précéder la livraison.");
        }
        Map<Integer, DetailBonLivraison> livraisonsParProduit = detailsLivraisonParProduit(livraison);
        Map<Integer, DetailBonReception> detailsSaisis = lireSaisies(form.getLignes());
        if (!detailsSaisis.keySet().equals(livraisonsParProduit.keySet())) {
            throw new IllegalArgumentException("La réception doit préciser chaque produit livré une seule fois.");
        }

        List<DetailBonReception> details = new ArrayList<>();
        for (DetailBonLivraison detailLivraison : livraison.getDetails()) {
            Integer produitId = detailLivraison.getProduit().getId();
            DetailBonReception saisie = detailsSaisis.get(produitId);
            BigDecimal quantite = saisie.getQuantiteRecu() == null
                    ? BigDecimal.ZERO : saisie.getQuantiteRecu();
            if (quantite.signum() < 0) {
                throw new IllegalArgumentException("La quantité reçue ne peut pas être négative.");
            }
            verifierQuantiteEntiere(quantite,
                    "Les quantités réceptionnées doivent être des nombres entiers pour la mise à jour du stock.");
            if (quantite.compareTo(detailLivraison.getQuantiteLivree()) > 0) {
                throw new IllegalArgumentException("La quantité conforme ne peut pas dépasser la quantité livrée pour "
                        + detailLivraison.getProduit().getLibelle() + ".");
            }
            String motifDetail = normaliser(saisie.getMotifDetail());
            if (quantite.compareTo(detailLivraison.getQuantiteLivree()) < 0
                    && motifDetail == null && normaliser(form.getMotifGeneral()) == null) {
                throw new IllegalArgumentException("Indiquez un motif pour toute quantité manquante ou non conforme.");
            }

            DetailBonReception detail = new DetailBonReception();
            detail.setBonReception(reception);
            detail.setProduit(detailLivraison.getProduit());
            detail.setQuantiteRecu(quantite);
            detail.setMotifDetail(motifDetail);
            details.add(detail);
        }

        reception.setBonLivraison(livraison);
        reception.setFournisseur(livraison.getBonCommande().getFournisseur());
        reception.setDateArrive(dateArrive);
        reception.setMotifGeneral(normaliser(form.getMotifGeneral()));
        reception.setStatut("BROUILLON");
        reception.getDetails().clear();
        reception.getDetails().addAll(details);
        return bonReceptionRepository.save(reception);
    }

    @Transactional
    public BonReception valider(Long id, Utilisateur utilisateur) {
        BonReception lecture = bonReceptionRepository.findCompletById(id)
                .orElseThrow(() -> new IllegalArgumentException("Bon de réception introuvable."));
        Long livraisonId = lecture.getBonLivraison().getId();
        Long commandeId = lecture.getBonLivraison().getBonCommande().getId();
        bonCommandeRepository.findByIdForUpdate(commandeId)
                .orElseThrow(() -> new IllegalArgumentException("Bon de commande introuvable."));
        bonLivraisonRepository.findByIdForUpdate(livraisonId)
                .orElseThrow(() -> new IllegalArgumentException("Bon de livraison introuvable."));
        BonLivraison livraison = chargerLivraison(livraisonId);
        verifierLivraisonRecevable(livraison);
        bonReceptionRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new IllegalArgumentException("Bon de réception introuvable."));
        BonReception reception = bonReceptionRepository.findCompletById(id)
                .orElseThrow(() -> new IllegalArgumentException("Bon de réception introuvable."));
        verifierBrouillon(reception);

        Map<Integer, DetailBonLivraison> livraisonsParProduit = detailsLivraisonParProduit(livraison);
        Map<Integer, DetailBonReception> receptionsParProduit = new HashMap<>();
        boolean anomalie = normaliser(reception.getMotifGeneral()) != null;
        BigDecimal quantiteConformeTotale = BigDecimal.ZERO;
        for (DetailBonReception detail : reception.getDetails()) {
            Integer produitId = detail.getProduit().getId();
            DetailBonLivraison ligneLivraison = livraisonsParProduit.get(produitId);
            if (ligneLivraison == null || receptionsParProduit.putIfAbsent(produitId, detail) != null) {
                throw new IllegalStateException("Les lignes de réception ne correspondent pas à la livraison.");
            }
            BigDecimal quantite = detail.getQuantiteRecu();
            if (quantite == null || quantite.signum() < 0
                    || quantite.compareTo(ligneLivraison.getQuantiteLivree()) > 0) {
                throw new IllegalStateException("Une quantité réceptionnée est invalide.");
            }
            verifierQuantiteEntiere(quantite,
                    "Les quantités réceptionnées doivent être des nombres entiers pour la mise à jour du stock.");
            boolean quantitePartielle = quantite.compareTo(ligneLivraison.getQuantiteLivree()) < 0;
            boolean motifDetail = normaliser(detail.getMotifDetail()) != null;
            if (quantitePartielle && !motifDetail && normaliser(reception.getMotifGeneral()) == null) {
                throw new IllegalStateException("Indiquez un motif pour toute quantité manquante ou non conforme.");
            }
            anomalie |= quantitePartielle || motifDetail;
            quantiteConformeTotale = quantiteConformeTotale.add(quantite);
        }
        if (!receptionsParProduit.keySet().equals(livraisonsParProduit.keySet())) {
            throw new IllegalStateException("La réception doit préciser chaque produit livré.");
        }

        reception.setStatut(!anomalie ? "CONFORME"
                : quantiteConformeTotale.signum() > 0 ? "PARTIELLEMENT_CONFORME" : "NON_CONFORME");
        reception = bonReceptionRepository.saveAndFlush(reception);
        if (quantiteConformeTotale.signum() > 0) {
            enregistrerEntreeStock(reception, livraison, utilisateur);
            factureService.creerDepuisReception(reception.getId(), utilisateur);
        }
        bonCommandeService.actualiserStatutApresReceptionOuRetour(commandeId);
        return reception;
    }

    @Transactional
    public BonReception annuler(Long id) {
        BonReception lecture = bonReceptionRepository.findCompletById(id)
                .orElseThrow(() -> new IllegalArgumentException("Bon de réception introuvable."));
        bonLivraisonRepository.findByIdForUpdate(lecture.getBonLivraison().getId())
                .orElseThrow(() -> new IllegalArgumentException("Bon de livraison introuvable."));
        bonReceptionRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new IllegalArgumentException("Bon de réception introuvable."));
        BonReception reception = bonReceptionRepository.findCompletById(id)
                .orElseThrow(() -> new IllegalArgumentException("Bon de réception introuvable."));
        verifierBrouillon(reception);
        reception.setStatut("ANNULE");
        return bonReceptionRepository.save(reception);
    }

    @Transactional(readOnly = true)
    public List<LigneReceptionVue> lignesPourDetail(Long receptionId) {
        BonReception reception = bonReceptionRepository.findCompletById(receptionId)
                .orElseThrow(() -> new IllegalArgumentException("Bon de réception introuvable."));
        BonLivraison livraison = chargerLivraison(reception.getBonLivraison().getId());
        Map<Integer, DetailBonReception> receptionsParProduit = reception.getDetails().stream()
                .collect(java.util.stream.Collectors.toMap(
                        detail -> detail.getProduit().getId(), detail -> detail));
        return livraison.getDetails().stream()
                .map(detailLivraison -> {
                    DetailBonReception detailReception = receptionsParProduit.get(
                            detailLivraison.getProduit().getId());
                    return new LigneReceptionVue(
                            detailLivraison.getProduit().getLibelle(),
                            detailLivraison.getQuantiteLivree(),
                            detailReception == null ? BigDecimal.ZERO : detailReception.getQuantiteRecu(),
                            detailReception == null ? null : detailReception.getMotifDetail());
                })
                .toList();
    }

    private void enregistrerEntreeStock(
            BonReception reception,
            BonLivraison livraison,
            Utilisateur utilisateur) {
        Departement departement = livraison.getBonCommande().getDepartement();
        if (departement == null) {
            throw new IllegalStateException("Le bon de commande n'a pas de département destinataire.");
        }
        Mouvement mouvement = new Mouvement();
        mouvement.setReference("RECEP-BL-" + livraison.getId() + "-BR-" + reception.getId());
        mouvement.setType("ENTREE");
        mouvement.setMotif("Réception du bon de livraison " + livraison.getReference()
                + " (bon de réception #" + reception.getId() + ")");
        mouvement.setDepartement(departement);
        mouvement.setUtilisateur(utilisateur);
        mouvement = mouvementRepository.save(mouvement);

        for (DetailBonReception detail : reception.getDetails()) {
            if (detail.getQuantiteRecu().signum() == 0) {
                continue;
            }
            DetailMouvement detailMouvement = new DetailMouvement();
            detailMouvement.setMouvement(mouvement);
            detailMouvement.setProduit(detail.getProduit());
            detailMouvement.setQuantite(detail.getQuantiteRecu().intValueExact());
            detailMouvementRepository.save(detailMouvement);
        }
        mouvementService.valider(mouvement.getId(), utilisateur);
    }

    private BonLivraison chargerLivraison(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Bon de livraison requis.");
        }
        return bonLivraisonRepository.findCompletById(id)
                .orElseThrow(() -> new IllegalArgumentException("Bon de livraison introuvable."));
    }

    private void verifierLivraisonRecevable(BonLivraison livraison) {
        if (!"VALIDE".equals(livraison.getStatut())) {
            throw new IllegalStateException("Seul un bon de livraison validé peut être réceptionné.");
        }
        if (livraison.getDetails().isEmpty()) {
            throw new IllegalStateException("Le bon de livraison ne contient aucune ligne.");
        }
    }

    private Map<Integer, DetailBonLivraison> detailsLivraisonParProduit(BonLivraison livraison) {
        Map<Integer, DetailBonLivraison> details = new HashMap<>();
        for (DetailBonLivraison detail : livraison.getDetails()) {
            if (details.putIfAbsent(detail.getProduit().getId(), detail) != null) {
                throw new IllegalStateException(
                        "Un produit apparaît plusieurs fois sur le bon de livraison.");
            }
        }
        return details;
    }

    private Map<Integer, DetailBonReception> lireSaisies(List<BonReceptionForm.Ligne> lignes) {
        Map<Integer, DetailBonReception> details = new HashMap<>();
        if (lignes == null) {
            return details;
        }
        for (BonReceptionForm.Ligne ligne : lignes) {
            if (ligne == null || ligne.getProduitId() == null
                    || details.containsKey(ligne.getProduitId())) {
                throw new IllegalArgumentException("Chaque produit doit apparaître une seule fois en réception.");
            }
            DetailBonReception detail = new DetailBonReception();
            detail.setQuantiteRecu(ligne.getQuantiteRecu());
            detail.setMotifDetail(ligne.getMotifDetail());
            details.put(ligne.getProduitId(), detail);
        }
        return details;
    }

    private String normaliser(String valeur) {
        return valeur == null || valeur.isBlank() ? null : valeur.trim();
    }

    private void verifierBrouillon(BonReception reception) {
        if (!"BROUILLON".equals(reception.getStatut())) {
            throw new IllegalStateException("Seul un bon de réception brouillon peut être modifié.");
        }
    }

    private void verifierQuantiteEntiere(BigDecimal quantite, String message) {
        if (quantite == null || quantite.stripTrailingZeros().scale() > 0
                || quantite.compareTo(BigDecimal.valueOf(Integer.MAX_VALUE)) > 0) {
            throw new IllegalArgumentException(message);
        }
    }

    public record BonReceptionFormulaire(BonReceptionForm form, BonLivraison livraison) {
    }

    public record LigneReceptionVue(
            String produit,
            BigDecimal quantiteLivree,
            BigDecimal quantiteRecu,
            String motifDetail) {
    }
}
