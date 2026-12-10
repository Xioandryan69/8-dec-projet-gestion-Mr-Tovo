package entreprise.si.service;

import entreprise.si.dto.ComparaisonIAResultDTO;
import entreprise.si.dto.CritereEvaluationDTO;
import entreprise.si.dto.CritereOptionDTO;
import entreprise.si.dto.FournisseurScoreDTO;
import entreprise.si.ia.GroqComparaisonService;
import entreprise.si.model.FournisseurComparaisonIA;
import entreprise.si.model.FournisseurReponse;
import entreprise.si.repository.FournisseurComparaisonIARepository;
import entreprise.si.repository.FournisseurReponseRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Service
public class FournisseurComparaisonIAService {

    private final FournisseurComparaisonDataService dataService;
    private final GroqComparaisonService groqService;
    private final FournisseurComparaisonIARepository comparaisonRepository;
    private final FournisseurReponseRepository fournisseurReponseRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public FournisseurComparaisonIAService(FournisseurComparaisonDataService dataService,
                                           GroqComparaisonService groqService,
                                           FournisseurComparaisonIARepository comparaisonRepository,
                                           FournisseurReponseRepository fournisseurReponseRepository) {
        this.dataService = dataService;
        this.groqService = groqService;
        this.comparaisonRepository = comparaisonRepository;
        this.fournisseurReponseRepository = fournisseurReponseRepository;
    }

    public List<CritereOptionDTO> criteresDisponibles(Integer demandeId) {
        return dataService.criteresDisponibles(demandeId);
    }

    public ComparaisonIAResultDTO analyser(Integer demandeId, List<Integer> criteresSelectionnes) {
        FournisseurComparaisonDataService.DonneesComparaison donnees =
                dataService.charger(demandeId, criteresSelectionnes);
        Map<String, FournisseurComparaisonDataService.OffreFournisseur> offresParReference =
                new LinkedHashMap<>();
        for (int index = 0; index < donnees.offres().size(); index++) {
            offresParReference.put("F" + (index + 1), donnees.offres().get(index));
        }

        String jsonEnvoye = creerDonneesIA(donnees, offresParReference);
        GroqComparaisonService.ResultatComparaison resultatGroq = groqService.analyser(jsonEnvoye);
        List<FournisseurScoreDTO> resultats;
        try {
            resultats = validerEtMapper(resultatGroq, offresParReference, donnees.criteres());
        } catch (IllegalStateException exception) {
            throw new ErreurValidationGroqException(
                    exception.getMessage(), jsonEnvoye, exception);
        }
        ResultatSauvegarde sauvegarde = new ResultatSauvegarde(
                resultatGroq.synthese(), resultats);

        FournisseurComparaisonIA analyse = new FournisseurComparaisonIA();
        analyse.setDemandeAchatId(demandeId);
        analyse.setCriteresSelectionnes(serialiser(criteresSelectionnes));
        analyse.setResultatJson(serialiser(sauvegarde));
        analyse.setModele(groqService.modeleConfigure());
        analyse = comparaisonRepository.saveAndFlush(analyse);

        return new ComparaisonIAResultDTO(
                analyse.getId(),
                sauvegarde.synthese(),
                List.copyOf(criteresSelectionnes),
                resultats,
                analyse.getDateAnalyse());
    }

    @Transactional(readOnly = true)
    public Optional<ComparaisonIAResultDTO> trouverAnalyse(Integer demandeId, Long analyseId) {
        Optional<FournisseurComparaisonIA> analyse = analyseId == null
                ? comparaisonRepository.findTopByDemandeAchatIdOrderByDateAnalyseDesc(demandeId)
                : comparaisonRepository.findByIdAndDemandeAchatId(analyseId, demandeId);
        return analyse.map(this::lireAnalyse).map(resultat -> actualiserDecisions(demandeId, resultat));
    }

    private String creerDonneesIA(
            FournisseurComparaisonDataService.DonneesComparaison donnees,
            Map<String, FournisseurComparaisonDataService.OffreFournisseur> offresParReference) {
        Map<String, Object> input = new LinkedHashMap<>();
        input.put("criteresChoisis", donnees.criteres().stream()
                .map(critere -> Map.of(
                        "critereId", critere.getId(),
                        "libelle", critere.getLibelle(),
                        "valeursDemandeesParProduit", critere.getValeursParProduit()))
                .toList());
        List<Map<String, Object>> offres = new ArrayList<>();
        Set<String> libellesCriteres = donnees.criteres().stream()
                .map(critere -> critere.getLibelle().toLowerCase(java.util.Locale.ROOT))
                .collect(Collectors.toSet());
        boolean comparerPrix = libellesCriteres.stream()
                .anyMatch(libelle -> libelle.contains("prix") || libelle.contains("cout")
                        || libelle.contains("coût") || libelle.contains("montant"));
        boolean comparerQuantite = libellesCriteres.stream()
                .anyMatch(libelle -> libelle.contains("quantite") || libelle.contains("quantité")
                        || libelle.contains("stock"));
        boolean comparerDelai = libellesCriteres.stream()
                .anyMatch(libelle -> libelle.contains("delai") || libelle.contains("délai")
                        || libelle.contains("livraison"));
        offresParReference.forEach((reference, offre) -> {
            Map<String, Object> offreInput = new LinkedHashMap<>();
            offreInput.put("reference", reference);
            offreInput.put("offreComplete", offre.complete());
            if (comparerPrix) {
                offreInput.put("montantTotal", offre.montantTotal());
            }
            offreInput.put("lignes", offre.lignes().stream().map(ligne -> {
                Map<String, Object> ligneInput = new LinkedHashMap<>();
                ligneInput.put("produit", ligne.produit());
                if (comparerQuantite) {
                    ligneInput.put("quantiteDemandee", ligne.quantiteDemandee());
                    ligneInput.put("quantiteProposee", ligne.quantiteProposee());
                }
                if (comparerPrix) {
                    ligneInput.put("prixUnitaire", ligne.prixUnitaire());
                    ligneInput.put("fraisLivraison", ligne.fraisLivraison());
                }
                if (comparerDelai) {
                    ligneInput.put("delaiLivraisonJours", ligne.delaiLivraisonJours());
                }
                ligneInput.put("criteres", ligne.criteres().stream()
                        .map(critere -> Map.of(
                                "critereId", critere.critereId(),
                                "libelle", critere.libelle(),
                                "valeurDemandee", critere.valeurDemandee(),
                                "valeurProposee", critere.valeurProposee() == null
                                        ? "" : critere.valeurProposee()))
                        .toList());
                return ligneInput;
            }).toList());
            offres.add(offreInput);
        });
        input.put("offres", offres);
        try {
            return objectMapper.writeValueAsString(input);
        } catch (RuntimeException exception) {
            throw new IllegalStateException("Impossible de préparer les offres pour Groq.", exception);
        }
    }

    private List<FournisseurScoreDTO> validerEtMapper(
            GroqComparaisonService.ResultatComparaison resultat,
            Map<String, FournisseurComparaisonDataService.OffreFournisseur> offresParReference,
            List<CritereOptionDTO> criteresSelectionnes) {
        if (resultat == null || resultat.synthese() == null || resultat.synthese().isBlank()
                || resultat.resultats() == null
                || resultat.resultats().size() != offresParReference.size()) {
            throw new IllegalStateException("Groq a retourné une comparaison incomplète.");
        }
        Map<Integer, CritereOptionDTO> criteresParId = criteresSelectionnes.stream()
                .collect(Collectors.toMap(CritereOptionDTO::getId, critere -> critere));
        Set<String> referencesVues = new HashSet<>();
        Set<Integer> rangsVus = new HashSet<>();
        List<FournisseurScoreDTO> resultats = new ArrayList<>();

        for (GroqComparaisonService.ResultatFournisseur resultatFournisseur : resultat.resultats()) {
            if (resultatFournisseur == null
                    || !offresParReference.containsKey(resultatFournisseur.reference())
                    || !referencesVues.add(resultatFournisseur.reference())) {
                throw new IllegalStateException("Groq a retourné une référence fournisseur inconnue ou dupliquée.");
            }
            if (resultatFournisseur.rang() == null
                    || resultatFournisseur.rang() < 1
                    || resultatFournisseur.rang() > offresParReference.size()
                    || !rangsVus.add(resultatFournisseur.rang())
                    || !scoreValide(resultatFournisseur.scoreTotal())
                    || resultatFournisseur.justification() == null
                    || resultatFournisseur.justification().isBlank()) {
                throw new IllegalStateException("Groq a retourné un classement ou un score invalide.");
            }
            List<GroqComparaisonService.ResultatCritere> evaluations =
                    resultatFournisseur.criteres();
            if (evaluations == null || evaluations.size() != criteresParId.size()) {
                throw new IllegalStateException("Groq n'a pas évalué exactement les critères sélectionnés.");
            }
            Set<Integer> criteresVus = new HashSet<>();
            List<CritereEvaluationDTO> criteresDTO = new ArrayList<>();
            for (GroqComparaisonService.ResultatCritere evaluation : evaluations) {
                CritereOptionDTO critere = evaluation == null
                        ? null : criteresParId.get(evaluation.critereId());
                if (critere == null || !criteresVus.add(evaluation.critereId())
                        || !scoreValide(evaluation.score())
                        || evaluation.analyse() == null
                        || evaluation.analyse().isBlank()) {
                    throw new IllegalStateException("Groq a retourné une évaluation de critère invalide.");
                }
                criteresDTO.add(new CritereEvaluationDTO(
                        critere.getId(), critere.getLibelle(), evaluation.score(), evaluation.analyse()));
            }
            if (!criteresVus.equals(criteresParId.keySet())) {
                throw new IllegalStateException("Groq a omis un critère sélectionné.");
            }

            FournisseurComparaisonDataService.OffreFournisseur offre =
                    offresParReference.get(resultatFournisseur.reference());
            FournisseurScoreDTO dto = new FournisseurScoreDTO();
            dto.setFournisseurId(offre.fournisseurId());
            dto.setNomFournisseur(offre.nomFournisseur());
            dto.setReponseId(offre.reponseId());
            dto.setReponseStatut(offre.reponseStatut());
            dto.setMontantTotal(offre.montantTotal());
            dto.setRang(resultatFournisseur.rang());
            dto.setScoreTotal(resultatFournisseur.scoreTotal());
            dto.setOffreComplete(offre.complete());
            dto.setCriteres(criteresDTO);
            dto.setAvantages(listeNonNulle(resultatFournisseur.avantages()));
            List<String> avertissements = new ArrayList<>(listeNonNulle(
                    resultatFournisseur.avertissements()));
            if (offre.aRisque()) {
                avertissements.add("Fournisseur signalé à risque; vérification humaine requise.");
            }
            dto.setAvertissements(avertissements.stream().distinct().toList());
            dto.setJustification(resultatFournisseur.justification());
            resultats.add(dto);
        }
        if (!referencesVues.equals(offresParReference.keySet())
                || rangsVus.size() != offresParReference.size()) {
            throw new IllegalStateException("Groq a omis une offre ou un rang du classement.");
        }
        return resultats.stream()
                .sorted(java.util.Comparator.comparing(FournisseurScoreDTO::getRang))
                .toList();
    }

    private ComparaisonIAResultDTO actualiserDecisions(
            Integer demandeId,
            ComparaisonIAResultDTO resultat) {
        Map<Integer, FournisseurReponse> reponsesParFournisseur =
                fournisseurReponseRepository.findByDemandeIdAvecLignes(demandeId).stream()
                        .collect(Collectors.toMap(
                                reponse -> reponse.getFournisseurDemande().getFournisseur().getId(),
                                reponse -> reponse,
                                (first, ignored) -> first));
        for (FournisseurScoreDTO score : resultat.resultats()) {
            FournisseurReponse reponse = reponsesParFournisseur.get(score.getFournisseurId());
            score.setReponseId(reponse == null ? null : reponse.getId());
            score.setReponseStatut(reponse == null ? null : reponse.getStatut());
        }
        return resultat;
    }

    private boolean scoreValide(Double score) {
        return score != null && Double.isFinite(score) && score >= 0 && score <= 100;
    }

    private List<String> listeNonNulle(List<String> values) {
        return values == null ? List.of() : values.stream()
                .filter(value -> value != null && !value.isBlank())
                .toList();
    }

    private String serialiser(Object valeur) {
        try {
            return objectMapper.writeValueAsString(valeur);
        } catch (RuntimeException exception) {
            throw new IllegalStateException("Impossible d'enregistrer la réponse Groq.", exception);
        }
    }

    private ComparaisonIAResultDTO lireAnalyse(FournisseurComparaisonIA analyse) {
        try {
            Integer[] criteres = objectMapper.readValue(
                    analyse.getCriteresSelectionnes(), Integer[].class);
            ResultatSauvegarde resultat = objectMapper.readValue(
                    analyse.getResultatJson(), ResultatSauvegarde.class);
            return new ComparaisonIAResultDTO(
                    analyse.getId(),
                    resultat.synthese(),
                    List.of(criteres),
                    resultat.resultats(),
                    analyse.getDateAnalyse());
        } catch (RuntimeException exception) {
            throw new IllegalStateException("L'analyse enregistrée est illisible.", exception);
        }
    }

    private record ResultatSauvegarde(String synthese, List<FournisseurScoreDTO> resultats) {
    }
}
