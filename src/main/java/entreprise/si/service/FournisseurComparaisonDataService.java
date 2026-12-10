package entreprise.si.service;

import entreprise.si.dto.CritereOptionDTO;
import entreprise.si.model.DemandeAchat;
import entreprise.si.model.DemandeAchatCritere;
import entreprise.si.model.DetailFournisseurDemande;
import entreprise.si.model.DetailFournisseurReponse;
import entreprise.si.model.Fournisseur;
import entreprise.si.model.FournisseurDemande;
import entreprise.si.model.FournisseurReponse;
import entreprise.si.model.FournisseurReponseCritere;
import entreprise.si.model.LigneDemande;
import entreprise.si.repository.DemandeAchatRepository;
import entreprise.si.repository.FournisseurDemandeRepository;
import entreprise.si.repository.FournisseurReponseCritereRepository;
import entreprise.si.repository.FournisseurReponseRepository;
import entreprise.si.repository.LigneDemandeRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FournisseurComparaisonDataService {

    private final DemandeAchatRepository demandeAchatRepository;
    private final LigneDemandeRepository ligneDemandeRepository;
    private final FournisseurDemandeRepository fournisseurDemandeRepository;
    private final FournisseurReponseRepository fournisseurReponseRepository;
    private final FournisseurReponseCritereRepository fournisseurReponseCritereRepository;

    public FournisseurComparaisonDataService(DemandeAchatRepository demandeAchatRepository,
                                             LigneDemandeRepository ligneDemandeRepository,
                                             FournisseurDemandeRepository fournisseurDemandeRepository,
                                             FournisseurReponseRepository fournisseurReponseRepository,
                                             FournisseurReponseCritereRepository fournisseurReponseCritereRepository) {
        this.demandeAchatRepository = demandeAchatRepository;
        this.ligneDemandeRepository = ligneDemandeRepository;
        this.fournisseurDemandeRepository = fournisseurDemandeRepository;
        this.fournisseurReponseRepository = fournisseurReponseRepository;
        this.fournisseurReponseCritereRepository = fournisseurReponseCritereRepository;
    }

    @Transactional(readOnly = true)
    public List<CritereOptionDTO> criteresDisponibles(Integer demandeId) {
        DemandeAchat demande = trouverDemande(demandeId);
        return construireOptions(ligneDemandeRepository.findCompletesByDemandeId(demande.getId()));
    }

    @Transactional(readOnly = true)
    public DonneesComparaison charger(Integer demandeId, List<Integer> criteresSelectionnes) {
        DemandeAchat demande = trouverDemande(demandeId);
        List<LigneDemande> lignes = ligneDemandeRepository.findCompletesByDemandeId(demandeId);
        List<CritereOptionDTO> options = construireOptions(lignes);
        Map<Integer, CritereOptionDTO> optionsParId = options.stream()
                .collect(Collectors.toMap(CritereOptionDTO::getId, option -> option));
        if (criteresSelectionnes == null || criteresSelectionnes.isEmpty()) {
            throw new IllegalArgumentException("Sélectionnez au moins un critère à comparer.");
        }
        if (new HashSet<>(criteresSelectionnes).size() != criteresSelectionnes.size()) {
            throw new IllegalArgumentException("Un critère ne peut être sélectionné qu'une seule fois.");
        }
        for (Integer critereId : criteresSelectionnes) {
            if (critereId == null || !optionsParId.containsKey(critereId)) {
                throw new IllegalArgumentException("Un critère sélectionné n'appartient pas à cette demande.");
            }
        }

        List<DemandeAchatCritere> criteresDemande = lignes.stream()
                .flatMap(ligne -> ligne.getCriteres().stream())
                .filter(critere -> criteresSelectionnes.contains(critere.getCritere().getId()))
                .toList();
        List<FournisseurDemande> sollicitations =
                fournisseurDemandeRepository.findSolicitationsByDemandeId(demandeId);
        List<FournisseurReponse> reponses =
                fournisseurReponseRepository.findByDemandeIdAvecLignes(demandeId);
        Map<Integer, FournisseurReponse> reponsesParSollicitation = reponses.stream()
                .collect(Collectors.toMap(
                        reponse -> reponse.getFournisseurDemande().getId(),
                        reponse -> reponse,
                        (first, ignored) -> first));

        List<Long> detailIds = reponses.stream()
                .flatMap(reponse -> reponse.getLignes().stream())
                .map(DetailFournisseurReponse::getId)
                .toList();
        Map<Long, List<FournisseurReponseCritere>> criteresParDetail = detailIds.isEmpty()
                ? Map.of()
                : fournisseurReponseCritereRepository.findByDetailReponseIds(detailIds).stream()
                        .collect(Collectors.groupingBy(
                                critere -> critere.getDetailFournisseurReponse().getId()));
        Map<Integer, LigneDemande> lignesParId = lignes.stream()
                .collect(Collectors.toMap(LigneDemande::getId, ligne -> ligne));

        List<OffreFournisseur> offres = new ArrayList<>();
        for (FournisseurDemande sollicitation : sollicitations) {
            Fournisseur fournisseur = sollicitation.getFournisseur();
            if ("BLOQUE".equalsIgnoreCase(fournisseur.getStatutRisque())
                    || "ANNULEE".equalsIgnoreCase(sollicitation.getStatut())) {
                continue;
            }
            FournisseurReponse reponse = reponsesParSollicitation.get(sollicitation.getId());
            if (reponse == null || !Set.of("RECUE", "RETENUE").contains(
                    reponse.getStatut().toUpperCase(java.util.Locale.ROOT))) {
                continue;
            }

            List<LigneDemande> lignesAttendues = sollicitation.getLignes().stream()
                    .filter(detail -> !"IGNORE".equalsIgnoreCase(detail.getStatut()))
                    .map(DetailFournisseurDemande::getLigneDemande)
                    .map(ligne -> lignesParId.get(ligne.getId()))
                    .filter(java.util.Objects::nonNull)
                    .distinct()
                    .toList();
            if (lignesAttendues.isEmpty()) {
                lignesAttendues = lignes;
            }
            offres.add(construireOffre(
                    fournisseur,
                    reponse,
                    lignesAttendues,
                    criteresDemande,
                    criteresParDetail));
        }
        if (offres.isEmpty()) {
            throw new IllegalStateException("Aucune réponse fournisseur éligible à comparer.");
        }

        return new DonneesComparaison(
                criteresSelectionnes.stream().map(optionsParId::get).toList(), offres);
    }

    private DemandeAchat trouverDemande(Integer demandeId) {
        return demandeAchatRepository.findContexteEvaluationById(demandeId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Demande d'achat introuvable : " + demandeId));
    }

    private List<CritereOptionDTO> construireOptions(List<LigneDemande> lignes) {
        Map<Integer, OptionBuilder> options = new LinkedHashMap<>();
        for (LigneDemande ligne : lignes) {
            for (DemandeAchatCritere critere : ligne.getCriteres()) {
                Integer id = critere.getCritere().getId();
                OptionBuilder option = options.computeIfAbsent(
                        id, ignored -> new OptionBuilder(id, critere.getCritere().getLibelle()));
                option.valeursParProduit.add(
                        ligne.getProduit().getLibelle() + " : " + critere.getValeur());
            }
        }
        return options.values().stream()
                .map(option -> new CritereOptionDTO(
                        option.id, option.libelle, List.copyOf(option.valeursParProduit)))
                .toList();
    }

    private OffreFournisseur construireOffre(Fournisseur fournisseur,
                                             FournisseurReponse reponse,
                                             List<LigneDemande> lignesAttendues,
                                             List<DemandeAchatCritere> criteresDemande,
                                             Map<Long, List<FournisseurReponseCritere>> criteresParDetail) {
        Map<Integer, DetailFournisseurReponse> reponsesParLigne = reponse.getLignes().stream()
                .collect(Collectors.toMap(
                        detail -> detail.getLigneDemande().getId(),
                        detail -> detail,
                        (first, ignored) -> first));
        List<LigneOffre> lignes = new ArrayList<>();
        boolean complete = true;
        for (LigneDemande ligne : lignesAttendues) {
            DetailFournisseurReponse detail = reponsesParLigne.get(ligne.getId());
            if (detail == null || Set.of("REJETE", "IGNORE").contains(
                    detail.getStatut().toUpperCase(java.util.Locale.ROOT))) {
                complete = false;
                lignes.add(new LigneOffre(
                        ligne.getProduit().getLibelle(),
                        ligne.getQuantite(),
                        null,
                        null,
                        null,
                        null,
                        List.of()));
                continue;
            }

            Map<Integer, String> valeursReponse = criteresParDetail
                    .getOrDefault(detail.getId(), List.of()).stream()
                    .collect(Collectors.toMap(
                            critere -> critere.getCritere().getId(),
                            FournisseurReponseCritere::getValeur,
                            (first, ignored) -> first));
            List<CritereOffre> criteres = criteresDemande.stream()
                    .filter(critere -> critere.getLigneDemande().getId().equals(ligne.getId()))
                    .map(critere -> new CritereOffre(
                            critere.getCritere().getId(),
                            critere.getCritere().getLibelle(),
                            critere.getValeur(),
                            valeursReponse.get(critere.getCritere().getId())))
                    .toList();
            if (criteres.stream().anyMatch(critere -> critere.valeurProposee() == null
                    || critere.valeurProposee().isBlank())) {
                complete = false;
            }
            lignes.add(new LigneOffre(
                    ligne.getProduit().getLibelle(),
                    ligne.getQuantite(),
                    detail.getQuantiteProposee(),
                    detail.getPrixUnitaire(),
                    detail.getPrixLivraison(),
                    detail.getDelaiLivraisonJours(),
                    criteres));
        }
        return new OffreFournisseur(
                fournisseur.getId(),
                fournisseur.getNom(),
                reponse.getId(),
                reponse.getStatut(),
                reponse.getMontantTotal(),
                complete,
                "A_RISQUE".equalsIgnoreCase(fournisseur.getStatutRisque()),
                lignes);
    }

    private static class OptionBuilder {
        private final Integer id;
        private final String libelle;
        private final List<String> valeursParProduit = new ArrayList<>();

        private OptionBuilder(Integer id, String libelle) {
            this.id = id;
            this.libelle = libelle;
        }
    }

    public record DonneesComparaison(
            List<CritereOptionDTO> criteres,
            List<OffreFournisseur> offres) {
    }

    public record OffreFournisseur(
            Integer fournisseurId,
            String nomFournisseur,
            Long reponseId,
            String reponseStatut,
            BigDecimal montantTotal,
            boolean complete,
            boolean aRisque,
            List<LigneOffre> lignes) {
    }

    public record LigneOffre(
            String produit,
            Integer quantiteDemandee,
            BigDecimal quantiteProposee,
            BigDecimal prixUnitaire,
            BigDecimal fraisLivraison,
            Integer delaiLivraisonJours,
            List<CritereOffre> criteres) {
    }

    public record CritereOffre(
            Integer critereId,
            String libelle,
            String valeurDemandee,
            String valeurProposee) {
    }
}
