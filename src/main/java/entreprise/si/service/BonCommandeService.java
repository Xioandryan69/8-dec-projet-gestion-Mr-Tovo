package entreprise.si.service;

import entreprise.si.dto.BonCommandeForm;
import entreprise.si.model.BonCommande;
import entreprise.si.model.BonLivraison;
import entreprise.si.model.BonReception;
import entreprise.si.model.BonRetour;
import entreprise.si.model.DemandeAchat;
import entreprise.si.model.DetailBonCommande;
import entreprise.si.model.DetailBonLivraison;
import entreprise.si.model.DetailBonReception;
import entreprise.si.model.DetailBonRetour;
import entreprise.si.model.DetailFournisseurReponse;
import entreprise.si.model.Fournisseur;
import entreprise.si.model.FournisseurReponse;
import entreprise.si.model.FournisseurReponseCritere;
import entreprise.si.model.Historique;
import entreprise.si.model.LigneDemande;
import entreprise.si.model.Utilisateur;
import entreprise.si.repository.BonCommandeRepository;
import entreprise.si.repository.BonLivraisonRepository;
import entreprise.si.repository.BonReceptionRepository;
import entreprise.si.repository.BonRetourRepository;
import entreprise.si.repository.DemandeAchatRepository;
import entreprise.si.repository.FournisseurReponseCritereRepository;
import entreprise.si.repository.FournisseurReponseRepository;
import entreprise.si.repository.FournisseurRepository;
import entreprise.si.repository.HistoriqueRepository;
import entreprise.si.service.EmailService.LigneBonCommandeEmail;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BonCommandeService {

    private static final Logger logger = LoggerFactory.getLogger(BonCommandeService.class);
    private static final List<String> STATUTS = List.of(
            "BROUILLON", "VALIDE", "ENVOYE", "PARTIELLEMENT_LIVRE", "LIVRE", "ANNULE");
    private static final List<String> STATUTS_RECEPTIONS_VALIDES =
            List.of("CONFORME", "PARTIELLEMENT_CONFORME");
    private static final List<String> STATUTS_RETOURS_VALIDES = List.of("VALIDE", "ENVOYE", "CLOTURE");

    private final BonCommandeRepository bonCommandeRepository;
    private final BonLivraisonRepository bonLivraisonRepository;
    private final BonReceptionRepository bonReceptionRepository;
    private final BonRetourRepository bonRetourRepository;
    private final DemandeAchatRepository demandeAchatRepository;
    private final FournisseurRepository fournisseurRepository;
    private final FournisseurReponseRepository fournisseurReponseRepository;
    private final FournisseurReponseCritereRepository fournisseurReponseCritereRepository;
    private final HistoriqueRepository historiqueRepository;
    private final EmailService emailService;

    public BonCommandeService(BonCommandeRepository bonCommandeRepository,
                              BonLivraisonRepository bonLivraisonRepository,
                              BonReceptionRepository bonReceptionRepository,
                              BonRetourRepository bonRetourRepository,
                              DemandeAchatRepository demandeAchatRepository,
                              FournisseurRepository fournisseurRepository,
                              FournisseurReponseRepository fournisseurReponseRepository,
                              FournisseurReponseCritereRepository fournisseurReponseCritereRepository,
                              HistoriqueRepository historiqueRepository,
                              EmailService emailService) {
        this.bonCommandeRepository = bonCommandeRepository;
        this.bonLivraisonRepository = bonLivraisonRepository;
        this.bonReceptionRepository = bonReceptionRepository;
        this.bonRetourRepository = bonRetourRepository;
        this.demandeAchatRepository = demandeAchatRepository;
        this.fournisseurRepository = fournisseurRepository;
        this.fournisseurReponseRepository = fournisseurReponseRepository;
        this.fournisseurReponseCritereRepository = fournisseurReponseCritereRepository;
        this.historiqueRepository = historiqueRepository;
        this.emailService = emailService;
    }

    @Transactional(readOnly = true)
    public List<BonCommande> findAll(String statut, Integer fournisseurId) {
        String statutFiltre = statut == null || statut.isBlank() ? null : statut.trim();
        if (statutFiltre != null && !STATUTS.contains(statutFiltre)) {
            throw new IllegalArgumentException("Statut de bon de commande invalide.");
        }
        return bonCommandeRepository.findAllCompletFiltre(statutFiltre, fournisseurId);
    }

    @Transactional(readOnly = true)
    public Optional<BonCommande> findById(Long id) {
        return bonCommandeRepository.findCompletById(id);
    }

    @Transactional(readOnly = true)
    public Optional<BonCommande> findByReponseId(Long reponseId) {
        return bonCommandeRepository.findByFournisseurReponseId(reponseId);
    }

    @Transactional(readOnly = true)
    public List<DemandeAchat> findDemandesValidees() {
        return demandeAchatRepository.findAllByStatutAvecLignes("VALIDEE");
    }

    @Transactional(readOnly = true)
    public Optional<DemandeAchat> findDemandeAvecLignes(Integer id) {
        return demandeAchatRepository.findAvecLignesById(id);
    }

    @Transactional(readOnly = true)
    public BonCommande preparerDepuisReponse(Integer reponseId, Utilisateur utilisateur) {
        return construireDepuisReponse(chargerReponse(reponseId), utilisateur);
    }

    @Transactional
    public BonCommande creerDepuisReponse(Integer reponseId, Utilisateur utilisateur) {
        FournisseurReponse reponse = chargerReponse(reponseId);
        Optional<BonCommande> existant = bonCommandeRepository.findByFournisseurReponseId(reponse.getId());
        if (existant.isPresent()) {
            return existant.get();
        }
        BonCommande bonCommande = construireDepuisReponse(reponse, utilisateur);
        return bonCommandeRepository.save(bonCommande);
    }

    @Transactional
    public BonCommande creerManuel(BonCommandeForm form, Utilisateur utilisateur) {
        if (form.getDemandeId() == null || form.getFournisseurId() == null) {
            throw new IllegalArgumentException("Sélectionnez une demande et un fournisseur.");
        }
        DemandeAchat demande = trouverDemandeValidee(form.getDemandeId());
        Fournisseur fournisseur = fournisseurRepository.findById(form.getFournisseurId())
                .orElseThrow(() -> new IllegalArgumentException("Fournisseur introuvable."));
        verifierFournisseurCommandable(fournisseur);

        BonCommande bonCommande;
        if (form.getId() == null) {
            bonCommande = new BonCommande();
            bonCommande.setUtilisateur(utilisateur);
        } else {
            bonCommande = chargerBrouillon(form.getId());
            if (!bonCommande.getDemandeAchat().getId().equals(form.getDemandeId())
                    || !bonCommande.getFournisseur().getId().equals(form.getFournisseurId())) {
                throw new IllegalArgumentException(
                        "La demande et le fournisseur ne peuvent pas être modifiés sur un bon existant.");
            }
        }

        bonCommande.setDemandeAchat(demande);
        bonCommande.setFournisseur(fournisseur);
        bonCommande.setDepartement(demande.getDepartement());
        bonCommande.setDateCommande(form.getDateCommande() == null ? LocalDate.now() : form.getDateCommande());
        if (form.getDateArriver() != null && form.getDateArriver().isBefore(bonCommande.getDateCommande())) {
            throw new IllegalArgumentException("La date d'arrivée prévue ne peut pas précéder la date de commande.");
        }
        bonCommande.setDateArriver(form.getDateArriver());
        bonCommande.setObservation(form.getObservation() == null ? null : form.getObservation().trim());
        bonCommande.setStatut("BROUILLON");
        remplacerDetails(bonCommande, demande, form.getLignes());
        return bonCommandeRepository.save(bonCommande);
    }

    @Transactional
    public BonCommande valider(Long id, Utilisateur utilisateur) {
        BonCommande bonCommande = chargerPourMutation(id);
        verifierStatut(bonCommande, "BROUILLON");
        verifierDetails(bonCommande);
        bonCommande.setStatut("VALIDE");
        enregistrerHistorique(bonCommande, utilisateur, "BON_COMMANDE_VALIDE");
        return bonCommandeRepository.save(bonCommande);
    }

    @Transactional
    public BonCommande envoyerEmail(Long id) {
        BonCommande bonCommande = chargerPourMutation(id);
        verifierStatut(bonCommande, "VALIDE");
        if (bonCommande.getFournisseur().getEmail() == null
                || bonCommande.getFournisseur().getEmail().isBlank()) {
            throw new IllegalStateException("Le fournisseur n'a pas d'adresse email.");
        }
        List<LigneBonCommandeEmail> lignes = bonCommande.getDetails().stream()
                .map(detail -> new LigneBonCommandeEmail(
                        detail.getProduit().getLibelle(),
                        detail.getQuantiteCommandee(),
                        detail.getPrixUnitaire(),
                        detail.getQuantiteCommandee().multiply(detail.getPrixUnitaire())))
                .toList();
        try {
            emailService.envoyerBonCommandeFournisseur(
                    bonCommande.getFournisseur().getEmail(),
                    bonCommande.getId(),
                    bonCommande.getDemandeAchat().getId(),
                    bonCommande.getDateCommande(),
                    bonCommande.getMontantTotal(),
                    lignes).join();
        } catch (CompletionException exception) {
            logger.error("Échec de l'envoi du bon de commande {}.", id, exception.getCause());
            throw new IllegalStateException(
                    "Le courriel du bon de commande n'a pas pu être envoyé. Vérifiez la configuration SMTP.",
                    exception.getCause());
        }
        bonCommande.setStatut("ENVOYE");
        return bonCommandeRepository.save(bonCommande);
    }

    @Transactional
    public BonCommande annuler(Long id, Utilisateur utilisateur) {
        BonCommande bonCommande = chargerPourMutation(id);
        if (!Set.of("BROUILLON", "VALIDE", "ENVOYE", "PARTIELLEMENT_LIVRE")
                .contains(bonCommande.getStatut())) {
            throw new IllegalStateException("Ce bon de commande ne peut plus être annulé.");
        }
        bonCommande.setStatut("ANNULE");
        enregistrerHistorique(bonCommande, utilisateur, "BON_COMMANDE_ANNULE");
        return bonCommandeRepository.save(bonCommande);
    }

    @Transactional
    public BonCommande marquerPartiellementLivre(Long id) {
        BonCommande bonCommande = chargerPourMutation(id);
        if (!Set.of("ENVOYE", "PARTIELLEMENT_LIVRE").contains(bonCommande.getStatut())) {
            throw new IllegalStateException("Seul un bon de commande envoyé peut recevoir une livraison.");
        }
        bonCommande.setStatut("PARTIELLEMENT_LIVRE");
        return bonCommandeRepository.save(bonCommande);
    }

    @Transactional
    public BonCommande actualiserStatutApresReceptionOuRetour(Long id) {
        bonCommandeRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new IllegalArgumentException("Bon de commande introuvable."));
        BonCommande bonCommande = chargerPourMutation(id);
        if (!Set.of("ENVOYE", "PARTIELLEMENT_LIVRE", "LIVRE").contains(bonCommande.getStatut())) {
            throw new IllegalStateException("Seul un bon de commande envoyé peut être actualisé après réception.");
        }
        Map<Long, BigDecimal> quantitesNettesRecues = new HashMap<>();
        for (BonLivraison livraison : bonLivraisonRepository.findByBonCommandeIdComplets(id)) {
            if (!"VALIDE".equals(livraison.getStatut())) {
                continue;
            }
            Map<Integer, Long> detailsCommandeParProduit = new HashMap<>();
            for (DetailBonLivraison detail : livraison.getDetails()) {
                if (detailsCommandeParProduit.putIfAbsent(
                        detail.getProduit().getId(), detail.getDetailBonCommande().getId()) != null) {
                    throw new IllegalStateException(
                            "Un produit apparaît plusieurs fois sur le bon de livraison.");
                }
            }
            for (BonReception reception : bonReceptionRepository.findByBonLivraisonIdAndStatutIn(
                    livraison.getId(), STATUTS_RECEPTIONS_VALIDES)) {
                for (DetailBonReception detail : reception.getDetails()) {
                    Long detailCommandeId = detailsCommandeParProduit.get(detail.getProduit().getId());
                    if (detailCommandeId == null) {
                        throw new IllegalStateException(
                                "Un produit réceptionné ne fait pas partie du bon de commande.");
                    }
                    quantitesNettesRecues.merge(detailCommandeId, detail.getQuantiteRecu(), BigDecimal::add);
                }
            }
            for (BonRetour retour : bonRetourRepository.findByBonLivraisonIdComplets(livraison.getId())) {
                if (!STATUTS_RETOURS_VALIDES.contains(retour.getStatut()) || retour.getBonReception() != null) {
                    continue;
                }
                for (DetailBonRetour detail : retour.getDetails()) {
                    Long detailCommandeId = detailsCommandeParProduit.get(detail.getProduit().getId());
                    if (detailCommandeId == null) {
                        throw new IllegalStateException(
                                "Un produit retourné ne fait pas partie du bon de commande.");
                    }
                    quantitesNettesRecues.merge(
                            detailCommandeId, detail.getQuantiteRetournee().negate(), BigDecimal::add);
                }
            }
        }
        boolean receptionComplete = !bonCommande.getDetails().isEmpty()
                && bonCommande.getDetails().stream().allMatch(detail ->
                        quantitesNettesRecues.getOrDefault(detail.getId(), BigDecimal.ZERO)
                                .compareTo(detail.getQuantiteCommandee()) >= 0);
        bonCommande.setStatut(receptionComplete ? "LIVRE" : "PARTIELLEMENT_LIVRE");
        return bonCommandeRepository.save(bonCommande);
    }

    private FournisseurReponse chargerReponse(Integer reponseId) {
        if (reponseId == null) {
            throw new IllegalArgumentException("Réponse fournisseur requise.");
        }
        return fournisseurReponseRepository.findCompletById(reponseId.longValue())
                .orElseThrow(() -> new IllegalArgumentException("Réponse fournisseur introuvable."));
    }

    private BonCommande construireDepuisReponse(FournisseurReponse reponse, Utilisateur utilisateur) {
        if (!"RETENUE".equals(reponse.getStatut())) {
            throw new IllegalStateException("Seule une réponse fournisseur retenue peut créer un bon de commande.");
        }
        DemandeAchat demande = reponse.getFournisseurDemande().getDemandeAchat();
        if (!"VALIDEE".equals(demande.getStatut())) {
            throw new IllegalStateException("La demande d'achat associée doit être validée.");
        }
        verifierFournisseurCommandable(reponse.getFournisseurDemande().getFournisseur());
        if (demande.getDepartement() == null) {
            throw new IllegalStateException("La demande d'achat n'a pas de département.");
        }

        List<DetailFournisseurReponse> offres = reponse.getLignes().stream()
                .filter(ligne -> !"REJETE".equalsIgnoreCase(ligne.getStatut())
                        && !"IGNORE".equalsIgnoreCase(ligne.getStatut()))
                .toList();
        if (offres.isEmpty()) {
            throw new IllegalStateException("La réponse retenue ne contient aucune ligne commandable.");
        }
        List<Long> detailIds = offres.stream().map(DetailFournisseurReponse::getId).toList();
        Map<Long, List<FournisseurReponseCritere>> criteresParLigne = detailIds.isEmpty()
                ? Map.of()
                : fournisseurReponseCritereRepository.findByDetailReponseIds(detailIds).stream()
                        .collect(java.util.stream.Collectors.groupingBy(
                                critere -> critere.getDetailFournisseurReponse().getId()));

        BonCommande bonCommande = new BonCommande();
        bonCommande.setDemandeAchat(demande);
        bonCommande.setFournisseur(reponse.getFournisseurDemande().getFournisseur());
        bonCommande.setDepartement(demande.getDepartement());
        bonCommande.setUtilisateur(utilisateur);
        bonCommande.setFournisseurReponse(reponse);
        bonCommande.setDateCommande(LocalDate.now());

        Integer delaiMaximum = null;
        for (DetailFournisseurReponse offre : offres) {
            LigneDemande ligneDemande = offre.getLigneDemande();
            if (!ligneDemande.getDemandeAchat().getId().equals(demande.getId())) {
                throw new IllegalStateException("Une ligne de la réponse n'appartient pas à la demande associée.");
            }
            if (ligneDemande.getQuantite() == null || ligneDemande.getQuantite() <= 0) {
                throw new IllegalStateException("Une quantité demandée est invalide.");
            }
            BigDecimal prixUnitaire = prixUnitaire(offre, criteresParLigne.getOrDefault(offre.getId(), List.of()));
            DetailBonCommande detail = new DetailBonCommande();
            detail.setBonCommande(bonCommande);
            detail.setProduit(ligneDemande.getProduit());
            detail.setQuantiteCommandee(BigDecimal.valueOf(ligneDemande.getQuantite()));
            detail.setPrixUnitaire(prixUnitaire);
            bonCommande.getDetails().add(detail);
            if (offre.getDelaiLivraisonJours() != null) {
                delaiMaximum = delaiMaximum == null
                        ? offre.getDelaiLivraisonJours()
                        : Math.max(delaiMaximum, offre.getDelaiLivraisonJours());
            }
        }
        bonCommande.setDateArriver(delaiMaximum == null
                ? null
                : bonCommande.getDateCommande().plusDays(delaiMaximum));
        calculerMontant(bonCommande);
        return bonCommande;
    }

    private BigDecimal prixUnitaire(
            DetailFournisseurReponse offre,
            List<FournisseurReponseCritere> criteres) {
        Optional<String> valeurPrix = criteres.stream()
                .filter(critere -> critere.getCritere().getLibelle() != null
                        && critere.getCritere().getLibelle().toLowerCase(Locale.ROOT).contains("prix"))
                .map(FournisseurReponseCritere::getValeur)
                .filter(valeur -> valeur != null && !valeur.isBlank())
                .findFirst();
        BigDecimal prix;
        if (valeurPrix.isPresent()) {
            prix = parserPrix(valeurPrix.get());
        } else {
            prix = offre.getPrixUnitaire();
        }
        if (prix == null || prix.signum() < 0) {
            throw new IllegalStateException("Le prix unitaire de la réponse retenue est invalide.");
        }
        return prix.setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal parserPrix(String valeur) {
        String numerique = valeur.trim().replaceAll("[^0-9,.-]", "");
        int derniereVirgule = numerique.lastIndexOf(',');
        int dernierPoint = numerique.lastIndexOf('.');
        if (derniereVirgule >= 0 && dernierPoint >= 0) {
            if (derniereVirgule > dernierPoint) {
                numerique = numerique.replace(".", "").replace(',', '.');
            } else {
                numerique = numerique.replace(",", "");
            }
        } else if (derniereVirgule >= 0) {
            numerique = numerique.replace(',', '.');
        }
        try {
            return new BigDecimal(numerique);
        } catch (NumberFormatException exception) {
            throw new IllegalStateException("La valeur du critère prix de la réponse est invalide.", exception);
        }
    }

    private DemandeAchat trouverDemandeValidee(Integer demandeId) {
        DemandeAchat demande = demandeAchatRepository.findAvecLignesById(demandeId)
                .orElseThrow(() -> new IllegalArgumentException("Demande d'achat introuvable."));
        if (!"VALIDEE".equals(demande.getStatut())) {
            throw new IllegalStateException("La demande d'achat doit être validée.");
        }
        return demande;
    }

    private void verifierFournisseurCommandable(Fournisseur fournisseur) {
        if ("BLOQUE".equalsIgnoreCase(fournisseur.getStatutRisque())) {
            throw new IllegalStateException("Un fournisseur bloqué ne peut pas recevoir de bon de commande.");
        }
    }

    private void remplacerDetails(BonCommande bonCommande, DemandeAchat demande, List<BonCommandeForm.Ligne> lignesForm) {
        if (lignesForm == null || lignesForm.isEmpty()) {
            throw new IllegalArgumentException("Ajoutez au moins une ligne au bon de commande.");
        }
        Map<Integer, LigneDemande> lignesDemande = new HashMap<>();
        demande.getLignes().forEach(ligne -> lignesDemande.put(ligne.getProduit().getId(), ligne));
        Set<Integer> produitsVus = new HashSet<>();
        bonCommande.getDetails().clear();
        BigDecimal total = BigDecimal.ZERO;
        for (BonCommandeForm.Ligne ligneForm : lignesForm) {
            if (!ligneForm.isSelectionnee()) {
                continue;
            }
            Integer produitId = ligneForm.getProduitId();
            if (produitId == null || !produitsVus.add(produitId)) {
                throw new IllegalArgumentException("Une ligne produit est invalide ou dupliquée.");
            }
            LigneDemande ligneDemande = lignesDemande.get(produitId);
            if (ligneDemande == null) {
                throw new IllegalArgumentException("Un produit sélectionné ne fait pas partie de cette demande.");
            }
            BigDecimal quantite = ligneForm.getQuantite();
            BigDecimal prix = ligneForm.getPrixUnitaire();
            if (quantite == null || quantite.signum() <= 0
                    || quantite.stripTrailingZeros().scale() > 0
                    || quantite.compareTo(BigDecimal.valueOf(ligneDemande.getQuantite())) > 0) {
                throw new IllegalArgumentException(
                        "La quantité commandée doit être un nombre entier positif et ne pas dépasser la quantité demandée.");
            }
            if (prix == null || prix.signum() < 0) {
                throw new IllegalArgumentException("Saisissez un prix unitaire valide pour chaque produit sélectionné.");
            }
            DetailBonCommande detail = new DetailBonCommande();
            detail.setBonCommande(bonCommande);
            detail.setProduit(ligneDemande.getProduit());
            detail.setQuantiteCommandee(quantite.setScale(2, RoundingMode.HALF_UP));
            detail.setPrixUnitaire(prix.setScale(2, RoundingMode.HALF_UP));
            bonCommande.getDetails().add(detail);
            total = total.add(detail.getQuantiteCommandee().multiply(detail.getPrixUnitaire()));
        }
        if (bonCommande.getDetails().isEmpty()) {
            throw new IllegalArgumentException("Sélectionnez au moins un produit à commander.");
        }
        bonCommande.setMontantTotal(total.setScale(2, RoundingMode.HALF_UP));
    }

    private void calculerMontant(BonCommande bonCommande) {
        BigDecimal total = bonCommande.getDetails().stream()
                .map(detail -> detail.getQuantiteCommandee().multiply(detail.getPrixUnitaire()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        bonCommande.setMontantTotal(total.setScale(2, RoundingMode.HALF_UP));
    }

    private BonCommande chargerPourMutation(Long id) {
        bonCommandeRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new IllegalArgumentException("Bon de commande introuvable : " + id));
        return bonCommandeRepository.findCompletById(id)
                .orElseThrow(() -> new IllegalArgumentException("Bon de commande introuvable : " + id));
    }

    private BonCommande chargerBrouillon(Long id) {
        BonCommande bonCommande = chargerPourMutation(id);
        verifierStatut(bonCommande, "BROUILLON");
        return bonCommande;
    }

    private void verifierStatut(BonCommande bonCommande, String statutAttendu) {
        if (!statutAttendu.equals(bonCommande.getStatut())) {
            throw new IllegalStateException("Le bon de commande doit être au statut " + statutAttendu + ".");
        }
    }

    private void verifierDetails(BonCommande bonCommande) {
        if (bonCommande.getDetails().isEmpty()
                || bonCommande.getMontantTotal() == null
                || bonCommande.getMontantTotal().signum() < 0) {
            throw new IllegalStateException("Le bon de commande doit contenir des lignes valides avant validation.");
        }
    }

    private void enregistrerHistorique(BonCommande bonCommande, Utilisateur utilisateur, String type) {
        if (bonCommande.getDepartement() == null) {
            throw new IllegalStateException("Le département est requis pour tracer cette action.");
        }
        for (DetailBonCommande detail : bonCommande.getDetails()) {
            Historique historique = new Historique();
            historique.setProduit(detail.getProduit());
            historique.setDepartement(bonCommande.getDepartement());
            historique.setUtilisateur(utilisateur);
            historique.setTypeMouvement(type);
            historique.setQuantite(0);
            historique.setMotif("Bon de commande #" + bonCommande.getId()
                    + " — quantité commandée : " + detail.getQuantiteCommandee()
                    + ", montant : " + detail.getQuantiteCommandee().multiply(detail.getPrixUnitaire()));
            historiqueRepository.save(historique);
        }
    }
}
