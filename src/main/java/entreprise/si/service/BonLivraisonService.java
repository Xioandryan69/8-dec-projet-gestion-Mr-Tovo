package entreprise.si.service;

import entreprise.si.dto.BonLivraisonForm;
import entreprise.si.model.BonCommande;
import entreprise.si.model.BonLivraison;
import entreprise.si.model.BonReception;
import entreprise.si.model.BonRetour;
import entreprise.si.model.DetailBonCommande;
import entreprise.si.model.DetailBonLivraison;
import entreprise.si.model.DetailBonReception;
import entreprise.si.model.DetailBonRetour;
import entreprise.si.model.Utilisateur;
import entreprise.si.repository.BonCommandeRepository;
import entreprise.si.repository.BonLivraisonRepository;
import entreprise.si.repository.BonReceptionRepository;
import entreprise.si.repository.BonRetourRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BonLivraisonService {

    private static final Set<String> STATUTS_COMMANDE_LIVRABLES =
            Set.of("ENVOYE", "PARTIELLEMENT_LIVRE");
    private static final List<String> STATUTS_RECEPTIONS_TRAITEES =
            List.of("CONFORME", "PARTIELLEMENT_CONFORME", "NON_CONFORME");
    private static final List<String> STATUTS_RECEPTIONS_VALIDES =
            List.of("CONFORME", "PARTIELLEMENT_CONFORME");
    private static final List<String> STATUTS_RETOURS_VALIDES = List.of("VALIDE", "ENVOYE", "CLOTURE");

    private final BonLivraisonRepository bonLivraisonRepository;
    private final BonCommandeRepository bonCommandeRepository;
    private final BonReceptionRepository bonReceptionRepository;
    private final BonRetourRepository bonRetourRepository;
    private final BonCommandeService bonCommandeService;

    public BonLivraisonService(BonLivraisonRepository bonLivraisonRepository,
                               BonCommandeRepository bonCommandeRepository,
                               BonReceptionRepository bonReceptionRepository,
                               BonRetourRepository bonRetourRepository,
                               BonCommandeService bonCommandeService) {
        this.bonLivraisonRepository = bonLivraisonRepository;
        this.bonCommandeRepository = bonCommandeRepository;
        this.bonReceptionRepository = bonReceptionRepository;
        this.bonRetourRepository = bonRetourRepository;
        this.bonCommandeService = bonCommandeService;
    }

    @Transactional(readOnly = true)
    public List<BonLivraison> findAll() {
        return bonLivraisonRepository.findAllComplets();
    }

    @Transactional(readOnly = true)
    public Optional<BonLivraison> findById(Long id) {
        return bonLivraisonRepository.findCompletById(id);
    }

    @Transactional(readOnly = true)
    public BonLivraisonFormulaire preparerFormulaire(BonLivraisonForm form) {
        BonCommande commande;
        BonLivraison existant = null;
        if (form.getId() == null) {
            commande = chargerCommande(form.getBonCommandeId());
            verifierCommandeLivrable(commande);
        } else {
            existant = bonLivraisonRepository.findCompletById(form.getId())
                    .orElseThrow(() -> new IllegalArgumentException("Bon de livraison introuvable."));
            if (!"BROUILLON".equals(existant.getStatut())) {
                throw new IllegalStateException("Seul un bon de livraison brouillon peut être modifié.");
            }
            commande = existant.getBonCommande();
            if (form.getBonCommandeId() != null
                    && !form.getBonCommandeId().equals(commande.getId())) {
                throw new IllegalArgumentException("La commande ne peut pas être modifiée.");
            }
            form.setBonCommandeId(commande.getId());
        }

        Map<Long, BigDecimal> dejaLivrees = quantitesEngageesOuRecues(commande.getId(), form.getId());
        Map<Long, BigDecimal> saisies = lireQuantitesSaisies(form.getLignes());
        Map<Long, BigDecimal> detailsExistants = new HashMap<>();
        if (existant != null && (form.getLignes() == null || form.getLignes().isEmpty())) {
            for (DetailBonLivraison detail : existant.getDetails()) {
                detailsExistants.put(detail.getDetailBonCommande().getId(), detail.getQuantiteLivree());
            }
        }

        List<BonLivraisonForm.Ligne> lignes = new ArrayList<>();
        for (DetailBonCommande detail : commande.getDetails()) {
            Long detailId = detail.getId();
            BigDecimal dejaLivree = dejaLivrees.getOrDefault(detailId, BigDecimal.ZERO);
            BonLivraisonForm.Ligne ligne = new BonLivraisonForm.Ligne();
            ligne.setDetailBonCommandeId(detailId);
            ligne.setProduit(detail.getProduit().getLibelle());
            ligne.setQuantiteCommandee(detail.getQuantiteCommandee());
            ligne.setQuantiteDejaLivree(dejaLivree);
            ligne.setQuantiteDisponible(detail.getQuantiteCommandee().subtract(dejaLivree));
            ligne.setQuantiteLivree(saisies.getOrDefault(
                    detailId, detailsExistants.getOrDefault(detailId, BigDecimal.ZERO)));
            lignes.add(ligne);
        }
        form.setLignes(lignes);
        return new BonLivraisonFormulaire(form, commande);
    }

    @Transactional
    public BonLivraison enregistrer(BonLivraisonForm form, Utilisateur utilisateur) {
        if (form == null || form.getBonCommandeId() == null) {
            throw new IllegalArgumentException("Bon de commande requis.");
        }
        bonCommandeRepository.findByIdForUpdate(form.getBonCommandeId())
                .orElseThrow(() -> new IllegalArgumentException("Bon de commande introuvable."));
        BonCommande commande = chargerCommande(form.getBonCommandeId());
        verifierCommandeLivrable(commande);

        BonLivraison livraison;
        if (form.getId() == null) {
            livraison = new BonLivraison();
            livraison.setBonCommande(commande);
            livraison.setUtilisateur(utilisateur);
        } else {
            bonLivraisonRepository.findByIdForUpdate(form.getId())
                    .orElseThrow(() -> new IllegalArgumentException("Bon de livraison introuvable."));
            livraison = bonLivraisonRepository.findCompletById(form.getId())
                    .orElseThrow(() -> new IllegalArgumentException("Bon de livraison introuvable."));
            verifierBrouillon(livraison);
            if (!livraison.getBonCommande().getId().equals(commande.getId())) {
                throw new IllegalArgumentException("La commande ne peut pas être modifiée.");
            }
        }

        LocalDate dateLivraison = form.getDateLivraison() == null
                ? LocalDate.now() : form.getDateLivraison();
        if (commande.getDateCommande() != null && dateLivraison.isBefore(commande.getDateCommande())) {
            throw new IllegalArgumentException("La date de livraison ne peut pas précéder la commande.");
        }

        Map<Long, DetailBonCommande> detailsCommande = commande.getDetails().stream()
                .collect(java.util.stream.Collectors.toMap(DetailBonCommande::getId, detail -> detail));
        Map<Long, BigDecimal> dejaLivrees =
                quantitesEngageesOuRecues(commande.getId(), livraison.getId());
        Set<Long> detailsVus = new HashSet<>();
        List<DetailBonLivraison> details = new ArrayList<>();
        if (form.getLignes() != null) {
            for (BonLivraisonForm.Ligne saisie : form.getLignes()) {
                if (saisie == null || saisie.getDetailBonCommandeId() == null
                        || !detailsVus.add(saisie.getDetailBonCommandeId())) {
                    throw new IllegalArgumentException("Chaque ligne doit référencer une seule ligne de commande.");
                }
                DetailBonCommande detailCommande = detailsCommande.get(saisie.getDetailBonCommandeId());
                if (detailCommande == null) {
                    throw new IllegalArgumentException("Une ligne ne fait pas partie de cette commande.");
                }
                BigDecimal quantite = saisie.getQuantiteLivree() == null
                        ? BigDecimal.ZERO : saisie.getQuantiteLivree();
                if (quantite.signum() < 0) {
                    throw new IllegalArgumentException("La quantité livrée ne peut pas être négative.");
                }
                if (quantite.signum() == 0) {
                    continue;
                }
                verifierQuantiteEntiere(quantite, "La quantité livrée doit être un nombre entier.");
                BigDecimal disponible = detailCommande.getQuantiteCommandee()
                        .subtract(dejaLivrees.getOrDefault(detailCommande.getId(), BigDecimal.ZERO));
                if (quantite.compareTo(disponible) > 0) {
                    throw new IllegalArgumentException("La quantité cumulée livrée dépasse la quantité commandée pour "
                            + detailCommande.getProduit().getLibelle() + ".");
                }

                DetailBonLivraison detail = new DetailBonLivraison();
                detail.setBonLivraison(livraison);
                detail.setDetailBonCommande(detailCommande);
                detail.setProduit(detailCommande.getProduit());
                detail.setQuantiteLivree(quantite);
                details.add(detail);
            }
        }
        if (details.isEmpty()) {
            throw new IllegalArgumentException("Saisissez au moins une quantité livrée supérieure à zéro.");
        }

        livraison.setBonCommande(commande);
        livraison.setDateLivraison(dateLivraison);
        livraison.setObservation(form.getObservation() == null ? null : form.getObservation().trim());
        livraison.setStatut("BROUILLON");
        livraison.getDetails().clear();
        livraison.getDetails().addAll(details);

        if (form.getId() == null) {
            livraison.setReference("BL-TEMP-" + UUID.randomUUID());
            livraison = bonLivraisonRepository.saveAndFlush(livraison);
            livraison.setReference(reference(livraison.getDateLivraison(), livraison.getId()));
        }
        return bonLivraisonRepository.saveAndFlush(livraison);
    }

    @Transactional
    public BonLivraison valider(Long id) {
        BonLivraison lecture = bonLivraisonRepository.findCompletById(id)
                .orElseThrow(() -> new IllegalArgumentException("Bon de livraison introuvable."));
        Long commandeId = lecture.getBonCommande().getId();
        bonCommandeRepository.findByIdForUpdate(commandeId)
                .orElseThrow(() -> new IllegalArgumentException("Bon de commande introuvable."));
        bonLivraisonRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new IllegalArgumentException("Bon de livraison introuvable."));
        BonLivraison livraison = bonLivraisonRepository.findCompletById(id)
                .orElseThrow(() -> new IllegalArgumentException("Bon de livraison introuvable."));
        verifierBrouillon(livraison);

        BonCommande commande = chargerCommande(commandeId);
        verifierCommandeLivrable(commande);
        if (livraison.getDetails().isEmpty()) {
            throw new IllegalStateException("Un bon de livraison doit contenir au moins une ligne.");
        }
        Map<Long, BigDecimal> dejaLivrees = quantitesEngageesOuRecues(commandeId, id);
        for (DetailBonLivraison detail : livraison.getDetails()) {
            BigDecimal cumul = dejaLivrees.getOrDefault(detail.getDetailBonCommande().getId(), BigDecimal.ZERO)
                    .add(detail.getQuantiteLivree());
            if (cumul.compareTo(detail.getDetailBonCommande().getQuantiteCommandee()) > 0) {
                throw new IllegalStateException("La quantité cumulée livrée dépasse la quantité commandée pour "
                        + detail.getProduit().getLibelle() + ".");
            }
            verifierQuantiteEntiere(detail.getQuantiteLivree(),
                    "La quantité livrée doit être un nombre entier.");
        }

        livraison.setStatut("VALIDE");
        livraison = bonLivraisonRepository.saveAndFlush(livraison);
        bonCommandeService.marquerPartiellementLivre(commandeId);
        return livraison;
    }

    @Transactional
    public BonLivraison annuler(Long id) {
        BonLivraison lecture = bonLivraisonRepository.findCompletById(id)
                .orElseThrow(() -> new IllegalArgumentException("Bon de livraison introuvable."));
        bonCommandeRepository.findByIdForUpdate(lecture.getBonCommande().getId())
                .orElseThrow(() -> new IllegalArgumentException("Bon de commande introuvable."));
        bonLivraisonRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new IllegalArgumentException("Bon de livraison introuvable."));
        BonLivraison livraison = bonLivraisonRepository.findCompletById(id)
                .orElseThrow(() -> new IllegalArgumentException("Bon de livraison introuvable."));
        verifierBrouillon(livraison);
        livraison.setStatut("ANNULE");
        return bonLivraisonRepository.save(livraison);
    }

    private BonCommande chargerCommande(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Bon de commande requis.");
        }
        return bonCommandeRepository.findCompletById(id)
                .orElseThrow(() -> new IllegalArgumentException("Bon de commande introuvable."));
    }

    private Map<Long, BigDecimal> quantitesEngageesOuRecues(Long commandeId, Long exclureLivraisonId) {
        Map<Long, BigDecimal> quantites = new HashMap<>();
        for (BonLivraison livraison : bonLivraisonRepository.findByBonCommandeIdComplets(commandeId)) {
            if (livraison.getId().equals(exclureLivraisonId) || "ANNULE".equals(livraison.getStatut())) {
                continue;
            }
            List<BonReception> receptionsTraitees = bonReceptionRepository
                    .findByBonLivraisonIdAndStatutIn(livraison.getId(), STATUTS_RECEPTIONS_TRAITEES);
            if (receptionsTraitees.isEmpty()) {
                if (Set.of("BROUILLON", "VALIDE").contains(livraison.getStatut())) {
                    for (DetailBonLivraison detail : livraison.getDetails()) {
                        quantites.merge(detail.getDetailBonCommande().getId(),
                                detail.getQuantiteLivree(), BigDecimal::add);
                    }
                }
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
            for (BonReception reception : receptionsTraitees) {
                if (!STATUTS_RECEPTIONS_VALIDES.contains(reception.getStatut())) {
                    continue;
                }
                for (DetailBonReception detail : reception.getDetails()) {
                    Long detailCommandeId = detailsCommandeParProduit.get(detail.getProduit().getId());
                    if (detailCommandeId == null) {
                        throw new IllegalStateException(
                                "Un produit réceptionné ne fait pas partie de cette livraison.");
                    }
                    quantites.merge(detailCommandeId, detail.getQuantiteRecu(), BigDecimal::add);
                }
            }
            for (BonRetour retour : bonRetourRepository.findByBonLivraisonIdComplets(livraison.getId())) {
                if (!STATUTS_RETOURS_VALIDES.contains(retour.getStatut()) || retour.getBonReception() != null) {
                    continue;
                }
                for (DetailBonRetour detail : retour.getDetails()) {
                    Long detailCommandeId = detailsCommandeParProduit.get(detail.getProduit().getId());
                    if (detailCommandeId == null) {
                        throw new IllegalStateException("Un produit retourné ne fait pas partie de cette livraison.");
                    }
                    quantites.merge(detailCommandeId, detail.getQuantiteRetournee().negate(), BigDecimal::add);
                }
            }
        }
        quantites.replaceAll((detailId, quantite) -> quantite.max(BigDecimal.ZERO));
        return quantites;
    }

    private Map<Long, BigDecimal> lireQuantitesSaisies(List<BonLivraisonForm.Ligne> lignes) {
        Map<Long, BigDecimal> quantites = new HashMap<>();
        if (lignes == null) {
            return quantites;
        }
        for (BonLivraisonForm.Ligne ligne : lignes) {
            if (ligne != null && ligne.getDetailBonCommandeId() != null
                    && ligne.getQuantiteLivree() != null) {
                quantites.put(ligne.getDetailBonCommandeId(), ligne.getQuantiteLivree());
            }
        }
        return quantites;
    }

    private String reference(LocalDate date, Long id) {
        return String.format(Locale.ROOT, "BL-%04d-%04d", date.getYear(), id);
    }

    private void verifierCommandeLivrable(BonCommande commande) {
        if (!STATUTS_COMMANDE_LIVRABLES.contains(commande.getStatut())) {
            throw new IllegalStateException("Seul un bon de commande envoyé peut être livré.");
        }
        if (commande.getDetails().isEmpty()) {
            throw new IllegalStateException("Le bon de commande ne contient aucune ligne.");
        }
        for (DetailBonCommande detail : commande.getDetails()) {
            verifierQuantiteEntiere(detail.getQuantiteCommandee(),
                    "Les quantités commandées doivent être des nombres entiers pour la gestion du stock.");
            if (detail.getQuantiteCommandee().signum() <= 0) {
                throw new IllegalStateException("Chaque quantité commandée doit être supérieure à zéro.");
            }
        }
    }

    private void verifierBrouillon(BonLivraison livraison) {
        if (!"BROUILLON".equals(livraison.getStatut())) {
            throw new IllegalStateException("Seul un bon de livraison brouillon peut être modifié.");
        }
    }

    private void verifierQuantiteEntiere(BigDecimal quantite, String message) {
        if (quantite == null || quantite.stripTrailingZeros().scale() > 0
                || quantite.compareTo(BigDecimal.valueOf(Integer.MAX_VALUE)) > 0) {
            throw new IllegalArgumentException(message);
        }
    }

    public record BonLivraisonFormulaire(BonLivraisonForm form, BonCommande commande) {
    }
}
