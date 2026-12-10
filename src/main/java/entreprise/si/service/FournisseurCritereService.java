package entreprise.si.service;

import entreprise.si.dto.FournisseurScoreDTO;
import entreprise.si.model.CategorieFournisseur;
import entreprise.si.model.Critere;
import entreprise.si.model.DemandeAchat;
import entreprise.si.model.DemandeAchatCritere;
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
import entreprise.si.repository.FournisseurRepository;
import entreprise.si.repository.LigneDemandeRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FournisseurCritereService {

    private static final Pattern PRIX_PATTERN =
            Pattern.compile("^\\s*([0-9]+(?:[.,][0-9]{1,2})?)\\s*(?:MGA|AR)?\\s*$",
                    Pattern.CASE_INSENSITIVE);
    private static final Pattern DELAI_PATTERN =
            Pattern.compile("^\\s*([0-9]+)\\s*(jours?|j|semaines?|sem|mois)?\\s*$",
                    Pattern.CASE_INSENSITIVE);

    private final DemandeAchatRepository demandeAchatRepository;
    private final LigneDemandeRepository ligneDemandeRepository;
    private final FournisseurDemandeRepository fournisseurDemandeRepository;
    private final FournisseurRepository fournisseurRepository;
    private final FournisseurReponseRepository fournisseurReponseRepository;
    private final FournisseurReponseCritereRepository fournisseurReponseCritereRepository;

    public FournisseurCritereService(DemandeAchatRepository demandeAchatRepository,
                                     LigneDemandeRepository ligneDemandeRepository,
                                     FournisseurDemandeRepository fournisseurDemandeRepository,
                                     FournisseurRepository fournisseurRepository,
                                     FournisseurReponseRepository fournisseurReponseRepository,
                                     FournisseurReponseCritereRepository fournisseurReponseCritereRepository) {
        this.demandeAchatRepository = demandeAchatRepository;
        this.ligneDemandeRepository = ligneDemandeRepository;
        this.fournisseurDemandeRepository = fournisseurDemandeRepository;
        this.fournisseurRepository = fournisseurRepository;
        this.fournisseurReponseRepository = fournisseurReponseRepository;
        this.fournisseurReponseCritereRepository = fournisseurReponseCritereRepository;
    }

    /**
     * Classe les fournisseurs sollicités; les risques restent éligibles avec avertissement,
     * tandis que les fournisseurs bloqués et les réponses rejetées sont exclus.
     */
    @Transactional(readOnly = true)
    public List<FournisseurScoreDTO> evaluerFournisseurs(DemandeAchat demande) {
        if (demande == null || demande.getId() == null) {
            throw new IllegalArgumentException("La demande d'achat doit posséder un identifiant.");
        }

        DemandeAchat demandeComplete = demandeAchatRepository.findContexteEvaluationById(demande.getId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Demande d'achat introuvable : " + demande.getId()));
        List<LigneDemande> lignes = ligneDemandeRepository.findCompletesByDemandeId(demande.getId());
        if (lignes.isEmpty()) {
            throw new IllegalStateException("La demande d'achat ne contient aucune ligne à comparer.");
        }

        List<FournisseurDemande> sollicitations =
                fournisseurDemandeRepository.findSolicitationsByDemandeId(demande.getId());
        if (sollicitations.isEmpty()) {
            return List.of();
        }

        List<Integer> fournisseurIds = sollicitations.stream()
                .map(fd -> fd.getFournisseur().getId())
                .distinct()
                .toList();
        fournisseurRepository.findWithCategoriesByIdIn(fournisseurIds);

        Map<Integer, FournisseurReponse> reponsesParSollicitation =
                fournisseurReponseRepository.findByDemandeIdAvecLignes(demande.getId()).stream()
                        .collect(Collectors.toMap(
                                r -> r.getFournisseurDemande().getId(), r -> r, (first, ignored) -> first));

        List<Long> ligneReponseIds = reponsesParSollicitation.values().stream()
                .flatMap(reponse -> reponse.getLignes().stream())
                .map(DetailFournisseurReponse::getId)
                .toList();
        Map<Long, List<FournisseurReponseCritere>> criteresParLigneReponse = ligneReponseIds.isEmpty()
                ? Map.of()
                : fournisseurReponseCritereRepository.findByDetailReponseIds(ligneReponseIds).stream()
                        .collect(Collectors.groupingBy(c -> c.getDetailFournisseurReponse().getId()));

        Map<Integer, LigneDemande> lignesParId = lignes.stream()
                .collect(Collectors.toMap(LigneDemande::getId, ligne -> ligne));
        List<Offre> offres = new ArrayList<>();
        for (FournisseurDemande sollicitation : sollicitations) {
            Fournisseur fournisseur = sollicitation.getFournisseur();
            if ("BLOQUE".equalsIgnoreCase(fournisseur.getStatutRisque())
                    || "ANNULEE".equalsIgnoreCase(sollicitation.getStatut())) {
                continue;
            }
            FournisseurReponse reponse = reponsesParSollicitation.get(sollicitation.getId());
            if (reponse != null && "REJETEE".equalsIgnoreCase(reponse.getStatut())) {
                continue;
            }
            if (reponse != null && !Set.of("RECUE", "RETENUE").contains(
                    reponse.getStatut().toUpperCase(Locale.ROOT))) {
                continue;
            }
            List<LigneDemande> lignesAttendues = sollicitation.getLignes().stream()
                    .map(detail -> lignesParId.get(detail.getLigneDemande().getId()))
                    .filter(ligne -> ligne != null)
                    .distinct()
                    .toList();
            if (lignesAttendues.isEmpty()) {
                lignesAttendues = lignes;
            }
            offres.add(construireOffre(sollicitation, reponse, lignesAttendues, criteresParLigneReponse));
        }

        Map<Integer, Integer> delaisMinimums = trouverDelaisMinimums(offres);
        BigDecimal prixMinimum = offres.stream()
                .filter(offre -> offre.complete && offre.montantTotal != null)
                .map(offre -> offre.montantTotal)
                .min(BigDecimal::compareTo)
                .orElse(null);

        DemandeAchat resultatDemande = demandeComplete;
        Set<Integer> sansReponse = offres.stream()
                .filter(offre -> offre.reponse == null)
                .map(offre -> offre.sollicitation.getFournisseur().getId())
                .collect(Collectors.toSet());
        return offres.stream()
                .map(offre -> construireResultat(offre, resultatDemande, delaisMinimums, prixMinimum))
                .sorted(Comparator.comparing(
                                (FournisseurScoreDTO dto) -> sansReponse.contains(dto.getFournisseurId()))
                        .thenComparing(FournisseurScoreDTO::getScoreTotal,
                                Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(FournisseurScoreDTO::isConforme, Comparator.reverseOrder())
                        .thenComparing(FournisseurScoreDTO::getScorePrix,
                                Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(FournisseurScoreDTO::getMontantTotal,
                                Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(FournisseurScoreDTO::getNomFournisseur,
                                Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER))
                        .thenComparing(FournisseurScoreDTO::getFournisseurId))
                .toList();
    }

    private Offre construireOffre(FournisseurDemande sollicitation,
                                  FournisseurReponse reponse,
                                  List<LigneDemande> lignesAttendues,
                                  Map<Long, List<FournisseurReponseCritere>> criteresParLigneReponse) {
        Offre offre = new Offre(sollicitation, reponse, lignesAttendues);
        if (reponse == null) {
            offre.avertissements.add("Aucune réponse reçue.");
            return offre;
        }

        Map<Integer, DetailFournisseurReponse> reponsesParLigne = reponse.getLignes().stream()
                .collect(Collectors.toMap(
                        detail -> detail.getLigneDemande().getId(), detail -> detail, (first, ignored) -> first));
        BigDecimal total = BigDecimal.ZERO;
        boolean prixComplets = true;
        boolean reponseComplete = true;
        for (LigneDemande ligne : lignesAttendues) {
            DetailFournisseurReponse detail = reponsesParLigne.get(ligne.getId());
            if (detail == null || Set.of("REJETE", "IGNORE").contains(detail.getStatut().toUpperCase(Locale.ROOT))) {
                prixComplets = false;
                reponseComplete = false;
                offre.conforme = false;
                offre.avertissements.add("Offre partielle : " + ligne.getProduit().getLibelle()
                        + " n'est pas proposé.");
                continue;
            }
            offre.nombreProduitsProposes++;

            List<FournisseurReponseCritere> valeurs =
                    criteresParLigneReponse.getOrDefault(detail.getId(), List.of());
            Map<String, String> valeursParRole = new HashMap<>();
            for (FournisseurReponseCritere valeur : valeurs) {
                String role = roleCritere(valeur.getCritere());
                if (role != null) {
                    valeursParRole.put(role, valeur.getValeur());
                }
            }

            BigDecimal prixCritere = lirePrix(valeursParRole.get("prix"));
            BigDecimal prix = prixCritere != null ? prixCritere : detail.getPrixUnitaire();
            if (prix == null) {
                prixComplets = false;
                reponseComplete = false;
                offre.conforme = false;
                offre.avertissements.add("Prix absent ou invalide pour " + ligne.getProduit().getLibelle() + ".");
            } else {
                BigDecimal montantLigne = prix.multiply(BigDecimal.valueOf(ligne.getQuantite()));
                if (detail.getPrixLivraison() != null) {
                    montantLigne = montantLigne.add(detail.getPrixLivraison());
                }
                total = total.add(montantLigne);
            }
            if (detail.getQuantiteProposee() != null && detail.getQuantiteProposee().signum() > 0
                    && detail.getQuantiteProposee().compareTo(BigDecimal.valueOf(ligne.getQuantite())) < 0) {
                prixComplets = false;
                reponseComplete = false;
                offre.conforme = false;
                offre.avertissements.add("Quantité proposée insuffisante pour "
                        + ligne.getProduit().getLibelle() + ".");
            }
            if (detail.getDelaiLivraisonJours() != null && detail.getDelaiLivraisonJours() > 0) {
                offre.delaisParLigne.put(ligne.getId(), detail.getDelaiLivraisonJours());
            }

            List<DemandeAchatCritere> criteresDemandes = ligne.getCriteres();
            for (DemandeAchatCritere critereDemande : criteresDemandes) {
                Critere critere = critereDemande.getCritere();
                String role = roleCritere(critere);
                String valeurProposee = role == null ? null : valeursParRole.get(role);
                if (role == null) {
                    valeurProposee = valeurPourCritere(valeurs, critere.getId());
                    if (valeurProposee == null) {
                        offre.avertissements.add("Critère « " + critere.getLibelle()
                                + " » non renseigné pour " + ligne.getProduit().getLibelle() + ".");
                        reponseComplete = false;
                        offre.conforme = false;
                    } else {
                        if (normaliser(critereDemande.getValeur()).equals(normaliser(valeurProposee))) {
                            offre.avantages.add("Critère « " + critere.getLibelle()
                                    + " » identique à la valeur demandée.");
                        } else {
                            offre.avertissements.add("Critère « " + critere.getLibelle()
                                    + " » différent : demandé « " + critereDemande.getValeur()
                                    + " », proposé « " + valeurProposee + " »; vérifier manuellement.");
                        }
                    }
                    continue;
                }
                if ("délai".equals(role)) {
                    Integer delaiDemande = lireDelai(critereDemande.getValeur());
                    Integer delaiPropose = detail.getDelaiLivraisonJours() != null
                            && detail.getDelaiLivraisonJours() > 0
                            ? detail.getDelaiLivraisonJours()
                            : lireDelai(valeurProposee);
                    if (delaiPropose == null) {
                        reponseComplete = false;
                        offre.conforme = false;
                        offre.avertissements.add("Délai absent ou invalide pour "
                                + ligne.getProduit().getLibelle() + ".");
                    } else {
                        offre.delaisParLigne.put(ligne.getId(), delaiPropose);
                        if (delaiDemande == null) {
                            offre.conforme = false;
                            offre.avertissements.add("Délai demandé non interprétable pour "
                                    + ligne.getProduit().getLibelle() + ".");
                        } else if (delaiPropose > delaiDemande) {
                            offre.conforme = false;
                            offre.avertissements.add("Délai proposé supérieur au maximum demandé pour "
                                    + ligne.getProduit().getLibelle() + ".");
                        }
                    }
                }
            }
        }
        offre.montantTotal = total;
        offre.complete = reponseComplete && prixComplets
                && offre.nombreProduitsProposes == lignesAttendues.size();
        if ("A_RISQUE".equalsIgnoreCase(sollicitation.getFournisseur().getStatutRisque())) {
            offre.avertissements.add("Fournisseur signalé à risque; conservé dans le classement avec avertissement.");
        }
        return offre;
    }

    private FournisseurScoreDTO construireResultat(Offre offre,
                                                    DemandeAchat demande,
                                                    Map<Integer, Integer> delaisMinimums,
                                                    BigDecimal prixMinimum) {
        Fournisseur fournisseur = offre.sollicitation.getFournisseur();
        FournisseurScoreDTO dto = new FournisseurScoreDTO();
        dto.setFournisseurId(fournisseur.getId());
        dto.setReponseId(offre.reponse == null ? null : offre.reponse.getId());
        dto.setReponseStatut(offre.reponse == null ? null : offre.reponse.getStatut());
        dto.setNomFournisseur(fournisseur.getNom());
        dto.setMontantTotal(offre.reponse == null ? null : offre.montantTotal);
        dto.setNombreProduitsDemandes(offre.lignesAttendues.size());
        dto.setNombreProduitsProposes(offre.nombreProduitsProposes);
        dto.setOffreComplete(offre.complete);
        dto.setConforme(offre.conforme);
        if (fournisseur.getVille() != null) {
            dto.setVille(fournisseur.getVille().getLibelle());
            if (fournisseur.getVille().getProvince() != null) {
                dto.setProvince(fournisseur.getVille().getProvince().getLibelle());
            }
        }

        dto.setScorePrix(offre.complete && prixMinimum != null && offre.montantTotal != null
                && offre.montantTotal.signum() > 0
                ? arrondir(prixMinimum.multiply(BigDecimal.valueOf(100))
                        .divide(offre.montantTotal, 4, RoundingMode.HALF_UP).doubleValue())
                : 0.0);
        dto.setScoreProximite(scoreProximite(demande, fournisseur, offre));
        dto.setScoreDelai(scoreDelai(offre, delaisMinimums));
        dto.setScoreSpecialite(scoreSpecialite(offre, fournisseur));
        double scoreGlobal = dto.getScorePrix() * 0.40
                + dto.getScoreProximite() * 0.20
                + dto.getScoreDelai() * 0.25
                + dto.getScoreSpecialite() * 0.15;
        dto.setScoreTotal(arrondir(scoreGlobal));

        if (offre.complete) {
            offre.avantages.add("Offre complète pour les lignes sollicitées.");
        } else {
            offre.avertissements.add("Offre incomplète ou données de prix manquantes.");
        }
        if (offre.conforme) {
            offre.avantages.add("Aucun dépassement de délai demandé détecté.");
        }
        if (offre.reponse != null && fournisseur.getVille() != null
                && demande.getDepartement() != null && demande.getDepartement().getVille() != null
                && fournisseur.getVille().getId().equals(demande.getDepartement().getVille().getId())) {
            offre.avantages.add("Fournisseur situé dans la même ville que le département demandeur.");
        }
        dto.setAvantages(offre.avantages.stream().distinct().toList());
        dto.setAvertissements(offre.avertissements.stream().distinct().toList());
        dto.setJustification(genererJustification(dto));
        return dto;
    }

    private double scoreProximite(DemandeAchat demande, Fournisseur fournisseur, Offre offre) {
        if (demande.getDepartement() == null || demande.getDepartement().getVille() == null
                || fournisseur.getVille() == null) {
            offre.avertissements.add("Localisation incomplète : proximité non calculable.");
            return 0;
        }
        if (demande.getDepartement().getVille().getId().equals(fournisseur.getVille().getId())) {
            return 100;
        }
        if (demande.getDepartement().getVille().getProvince() != null
                && fournisseur.getVille().getProvince() != null
                && demande.getDepartement().getVille().getProvince().getId()
                        .equals(fournisseur.getVille().getProvince().getId())) {
            return 60;
        }
        return 20;
    }

    private double scoreDelai(Offre offre, Map<Integer, Integer> delaisMinimums) {
        long quantiteTotale = 0;
        double scorePondere = 0;
        for (LigneDemande ligne : offre.lignesAttendues) {
            Integer delai = offre.delaisParLigne.get(ligne.getId());
            Integer minimum = delaisMinimums.get(ligne.getId());
            if (delai != null && minimum != null && delai > 0) {
                scorePondere += (minimum.doubleValue() / delai) * 100 * ligne.getQuantite();
                quantiteTotale += ligne.getQuantite();
            }
        }
        return quantiteTotale == 0 ? 0 : arrondir(scorePondere / quantiteTotale);
    }

    private double scoreSpecialite(Offre offre, Fournisseur fournisseur) {
        if (offre.lignesAttendues.isEmpty()) {
            return 0;
        }
        Set<Integer> categories = fournisseur.getCategories().stream()
                .map(CategorieFournisseur::getCategorie)
                .filter(categorie -> categorie != null)
                .map(categorie -> categorie.getId())
                .collect(Collectors.toSet());
        long correspondances = offre.lignesAttendues.stream()
                .filter(ligne -> ligne.getProduit().getCategorie() != null
                        && categories.contains(ligne.getProduit().getCategorie().getId()))
                .count();
        if (offre.lignesAttendues.stream().anyMatch(ligne -> ligne.getProduit().getCategorie() == null)) {
            offre.avertissements.add("Catégorie manquante pour un ou plusieurs produits demandés.");
        }
        return arrondir((double) correspondances * 100 / offre.lignesAttendues.size());
    }

    private Map<Integer, Integer> trouverDelaisMinimums(List<Offre> offres) {
        Map<Integer, Integer> minimums = new HashMap<>();
        for (Offre offre : offres) {
            if (!offre.complete) {
                continue;
            }
            offre.delaisParLigne.forEach((ligneId, delai) ->
                    minimums.merge(ligneId, delai, Math::min));
        }
        return minimums;
    }

    private String genererJustification(FournisseurScoreDTO dto) {
        return "Score " + dto.getScoreTotal() + "/100 (prix " + dto.getScorePrix()
                + ", proximité " + dto.getScoreProximite() + ", délai " + dto.getScoreDelai()
                + ", spécialité " + dto.getScoreSpecialite() + "). "
                + (dto.isConforme() ? "Offre conforme aux délais fournis." : "Vérifier les avertissements.");
    }

    private String roleCritere(Critere critere) {
        String libelle = normaliser(critere.getLibelle());
        if (libelle.equals("prix") || libelle.startsWith("prix ") || libelle.startsWith("cout ")) {
            return "prix";
        }
        if (libelle.contains("delai") || libelle.contains("livraison")) {
            return "délai";
        }
        return null;
    }

    private String valeurPourCritere(List<FournisseurReponseCritere> valeurs, Integer critereId) {
        return valeurs.stream()
                .filter(valeur -> valeur.getCritere().getId().equals(critereId))
                .map(FournisseurReponseCritere::getValeur)
                .findFirst()
                .orElse(null);
    }

    private BigDecimal lirePrix(String valeur) {
        if (valeur == null) {
            return null;
        }
        Matcher matcher = PRIX_PATTERN.matcher(valeur);
        if (!matcher.matches()) {
            return null;
        }
        try {
            BigDecimal prix = new BigDecimal(matcher.group(1).replace(',', '.'));
            return prix.signum() > 0 ? prix : null;
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private Integer lireDelai(String valeur) {
        if (valeur == null) {
            return null;
        }
        Matcher matcher = DELAI_PATTERN.matcher(valeur);
        if (!matcher.matches()) {
            return null;
        }
        try {
            int montant = Integer.parseInt(matcher.group(1));
            String unite = matcher.group(2);
            if (unite != null && unite.toLowerCase(Locale.ROOT).startsWith("sem")) {
                montant = Math.multiplyExact(montant, 7);
            } else if (unite != null && unite.toLowerCase(Locale.ROOT).startsWith("m")) {
                montant = Math.multiplyExact(montant, 30);
            }
            return montant > 0 ? montant : null;
        } catch (ArithmeticException | NumberFormatException exception) {
            return null;
        }
    }

    private String normaliser(String valeur) {
        return Normalizer.normalize(valeur == null ? "" : valeur, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT)
                .trim()
                .replaceAll("\\s+", " ");
    }

    private double arrondir(double valeur) {
        return BigDecimal.valueOf(valeur).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    private static final class Offre {
        private final FournisseurDemande sollicitation;
        private final FournisseurReponse reponse;
        private final List<LigneDemande> lignesAttendues;
        private final Map<Integer, Integer> delaisParLigne = new HashMap<>();
        private final List<String> avantages = new ArrayList<>();
        private final List<String> avertissements = new ArrayList<>();
        private BigDecimal montantTotal;
        private int nombreProduitsProposes;
        private boolean complete;
        private boolean conforme;

        private Offre(FournisseurDemande sollicitation,
                      FournisseurReponse reponse,
                      List<LigneDemande> lignesAttendues) {
            this.sollicitation = sollicitation;
            this.reponse = reponse;
            this.lignesAttendues = lignesAttendues;
            this.conforme = reponse != null;
        }
    }
}
