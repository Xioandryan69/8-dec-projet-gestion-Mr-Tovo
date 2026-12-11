package entreprise.si.service;

import entreprise.si.model.DetailFournisseurDemande;
import entreprise.si.model.DetailFournisseurReponse;
import entreprise.si.model.DemandeAchatCritere;
import entreprise.si.model.FournisseurReponseCritere;
import entreprise.si.model.Fournisseur;
import entreprise.si.model.FournisseurDemande;
import entreprise.si.model.FournisseurReponse;
import entreprise.si.model.LigneDemande;
import entreprise.si.model.DemandeAchat;
import entreprise.si.repository.CritereRepository;
import entreprise.si.repository.DemandeAchatCritereRepository;
import entreprise.si.repository.DetailFournisseurDemandeRepository;
import entreprise.si.repository.DetailFournisseurReponseRepository;
import entreprise.si.repository.FournisseurReponseCritereRepository;
import entreprise.si.repository.FournisseurDemandeRepository;
import entreprise.si.repository.FournisseurReponseRepository;
import java.util.concurrent.CompletionException;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class FournisseurDemandeService {

    private static final Logger logger = LoggerFactory.getLogger(FournisseurDemandeService.class);

    private final FournisseurDemandeRepository fournisseurDemandeRepository;
    private final DetailFournisseurDemandeRepository detailFournisseurDemandeRepository;
    private final FournisseurReponseRepository fournisseurReponseRepository;
    private final DetailFournisseurReponseRepository detailFournisseurReponseRepository;
    private final FournisseurReponseCritereRepository fournisseurReponseCritereRepository;
    private final DemandeAchatCritereRepository demandeAchatCritereRepository;
    private final CritereRepository critereRepository;
    private final EmailService emailService;
    private final DemandeAchatService demandeAchatService;
    private final FournisseurReponseExcelService excelService;

    public FournisseurDemandeService(FournisseurDemandeRepository fournisseurDemandeRepository,
                                     DetailFournisseurDemandeRepository detailFournisseurDemandeRepository,
                                     FournisseurReponseRepository fournisseurReponseRepository,
                                     DetailFournisseurReponseRepository detailFournisseurReponseRepository,
                                     FournisseurReponseCritereRepository fournisseurReponseCritereRepository,
                                     DemandeAchatCritereRepository demandeAchatCritereRepository,
                                     CritereRepository critereRepository,
                                     EmailService emailService,
                                     DemandeAchatService demandeAchatService,
                                     FournisseurReponseExcelService excelService) {
        this.fournisseurDemandeRepository = fournisseurDemandeRepository;
        this.detailFournisseurDemandeRepository = detailFournisseurDemandeRepository;
        this.fournisseurReponseRepository = fournisseurReponseRepository;
        this.detailFournisseurReponseRepository = detailFournisseurReponseRepository;
        this.fournisseurReponseCritereRepository = fournisseurReponseCritereRepository;
        this.demandeAchatCritereRepository = demandeAchatCritereRepository;
        this.critereRepository = critereRepository;
        this.emailService = emailService;
        this.demandeAchatService = demandeAchatService;
        this.excelService = excelService;
    }

    public List<FournisseurDemande> findByDemande(Integer demandeId) {
        return fournisseurDemandeRepository.findByDemandeId(demandeId);
    }

    public Optional<FournisseurDemande> findById(Integer id) {
        return fournisseurDemandeRepository.findCompletById(id);
    }

    @Transactional(readOnly = true)
    public byte[] genererModeleReponse(Integer fournisseurDemandeId) {
        FournisseurDemande fd = fournisseurDemandeRepository.findCompletById(fournisseurDemandeId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Demande fournisseur introuvable : " + fournisseurDemandeId));
        List<LigneDemande> lignes = fd.getLignes().stream()
                .map(DetailFournisseurDemande::getLigneDemande)
                .toList();
        List<DemandeAchatCritere> criteres = lignes.stream()
                .flatMap(ligne -> demandeAchatCritereRepository.findByLigneId(ligne.getId()).stream())
                .toList();
        return excelService.generer(
                fd.getDemandeAchat().getId(),
                fd.getDemandeAchat().getMotif(),
                lignes,
                criteres);
    }

    public Optional<FournisseurReponse> findResponseByDemandeFournisseur(Integer fournisseurDemandeId) {
        return fournisseurReponseRepository.findByFournisseurDemandeId(fournisseurDemandeId);
    }

    public java.util.List<DemandeAchatCritere> findCriteresLigne(Integer ligneDemandeId) {
        return demandeAchatCritereRepository.findByLigneId(ligneDemandeId);
    }

    @Transactional
    public FournisseurDemande envoyer(Integer demandeId,
                                      Fournisseur fournisseur,
                                      List<LigneDemande> lignesSelectionnees) {
        DemandeAchat demande = demandeAchatService.getDemandeAvecLignes(demandeId)
                .orElseThrow(() -> new IllegalArgumentException("Demande introuvable : " + demandeId));
        if (!"VALIDEE".equals(demande.getStatut())) {
            throw new IllegalStateException("La demande doit être validée avant l'envoi fournisseur.");
        }
        if (lignesSelectionnees == null || lignesSelectionnees.isEmpty()) {
            throw new IllegalArgumentException("Sélectionnez au moins une ligne de demande.");
        }
        Optional<FournisseurDemande> envoiExistant =
                fournisseurDemandeRepository.findByDemandeAchatIdAndFournisseurId(
                        demandeId, fournisseur.getId());
        if (envoiExistant.isPresent()) {
            return envoiExistant.get();
        }

        FournisseurDemande fd = new FournisseurDemande();
        fd.setReference("DA-" + demande.getId() + "-" + UUID.randomUUID().toString().substring(0, 8));
        fd.setDemandeAchat(demande);
        fd.setFournisseur(fournisseur);
        fd.setStatut("A_ENVOYER");
        fd = fournisseurDemandeRepository.save(fd);

        for (LigneDemande ligne : lignesSelectionnees) {
            DetailFournisseurDemande detail = new DetailFournisseurDemande();
            detail.setFournisseurDemande(fd);
            detail.setLigneDemande(ligne);
            detail.setStatut("EN_ATTENTE");
            fd.getLignes().add(detailFournisseurDemandeRepository.save(detail));
        }

        fd.setStatut("EN_COURS");
        fd = fournisseurDemandeRepository.save(fd);
        planifierEnvoi(fd, demande, lignesSelectionnees);
        return fd;
    }

    @Transactional
    public FournisseurDemande reenvoyer(Integer fournisseurDemandeId) {
        FournisseurDemande fd = fournisseurDemandeRepository.findCompletById(fournisseurDemandeId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Demande fournisseur introuvable : " + fournisseurDemandeId));
        if (!"ECHEC".equals(fd.getStatut())) {
            throw new IllegalStateException("Seuls les envois en échec peuvent être renvoyés.");
        }
        if (fournisseurReponseRepository.findByFournisseurDemandeId(fournisseurDemandeId).isPresent()) {
            throw new IllegalStateException("Une réponse fournisseur existe déjà pour cet envoi.");
        }
        if (fournisseurDemandeRepository.marquerEnCoursSiEchec(fournisseurDemandeId) == 0) {
            throw new IllegalStateException("L'envoi a déjà été relancé ou son statut a changé.");
        }

        fd.setStatut("EN_COURS");
        fd.setDateEnvoi(null);
        List<LigneDemande> lignes = fd.getLignes().stream()
                .map(DetailFournisseurDemande::getLigneDemande)
                .toList();
        planifierEnvoi(fd, fd.getDemandeAchat(), lignes);
        return fd;
    }

    private void planifierEnvoi(FournisseurDemande fd,
                               DemandeAchat demande,
                               List<LigneDemande> lignesSelectionnees) {
        List<DemandeAchatCritere> criteres = lignesSelectionnees.stream()
                .flatMap(ligne -> demandeAchatCritereRepository.findByLigneId(ligne.getId()).stream())
                .toList();
        byte[] fichierExcel = excelService.generer(
                demande.getId(), demande.getMotif(), lignesSelectionnees, criteres);
        List<EmailService.LigneDemandeEmail> lignesEmail = lignesSelectionnees.stream()
                .map(ligne -> new EmailService.LigneDemandeEmail(
                        ligne.getProduit().getLibelle(),
                        ligne.getQuantite(),
                        demandeAchatCritereRepository.findByLigneId(ligne.getId()).stream()
                                .map(critere -> critere.getCritere().getLibelle() + " : " + critere.getValeur())
                                .reduce((left, right) -> left + "; " + right)
                                .orElse("")))
                .toList();
        Integer fournisseurDemandeId = fd.getId();
        String emailFournisseur = fd.getFournisseur().getEmail();
        Integer idDemande = demande.getId();
        String motif = demande.getMotif();
        String reference = fd.getReference();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                try {
                    emailService.envoyerDemandeAchatFournisseur(
                                    emailFournisseur, idDemande,
                                    "[REFERENCE=" + reference + "]" + motif,
                                    lignesEmail, fichierExcel)
                            .whenComplete((ignored, failure) ->
                                    finaliserEnvoiAsynchrone(fournisseurDemandeId, failure));
                } catch (RuntimeException failure) {
                    finaliserEnvoiAsynchrone(fournisseurDemandeId, failure);
                }
            }
        });
    }

    private void finaliserEnvoiAsynchrone(Integer fournisseurDemandeId, Throwable failure) {
        String statut = failure == null ? "ENVOYEE" : "ECHEC";
        LocalDateTime dateEnvoi = failure == null ? LocalDateTime.now() : null;
        if (failure != null) {
            Throwable cause = failure instanceof CompletionException && failure.getCause() != null
                    ? failure.getCause()
                    : failure;
            logger.error("Échec de l'envoi du courriel pour la demande fournisseur {}.",
                    fournisseurDemandeId, cause);
        }
        try {
            int lignesModifiees = fournisseurDemandeRepository.finaliserEnvoi(
                    fournisseurDemandeId, statut, dateEnvoi);
            if (lignesModifiees == 0) {
                logger.warn("Le statut de la demande fournisseur {} a changé avant la fin de l'envoi.",
                        fournisseurDemandeId);
            }
        } catch (RuntimeException exception) {
            logger.error("Impossible de mettre à jour le statut de la demande fournisseur {}.",
                    fournisseurDemandeId, exception);
        }
    }

    @Transactional
    public FournisseurReponse recevoirResponse(Integer fournisseurDemandeId,
                                               String pathDocument,
                                               MultipartFile fichierReponse) {
        FournisseurDemande fd = fournisseurDemandeRepository.findCompletById(fournisseurDemandeId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Demande fournisseur introuvable : " + fournisseurDemandeId));

        if (fichierReponse == null || fichierReponse.isEmpty()) {
            throw new IllegalArgumentException("Le fichier Excel complété par le fournisseur est obligatoire.");
        }
        List<LigneDemande> lignes = fd.getLignes().stream()
                .map(DetailFournisseurDemande::getLigneDemande)
                .toList();
        List<DemandeAchatCritere> criteresDemandes = lignes.stream()
                .flatMap(ligne -> demandeAchatCritereRepository.findByLigneId(ligne.getId()).stream())
                .toList();
        FournisseurReponseExcelService.ReponseImport reponseImport;
        try (var input = fichierReponse.getInputStream()) {
            reponseImport = excelService.lire(input, lignes, criteresDemandes);
        } catch (IOException exception) {
            throw new IllegalArgumentException("Impossible de lire le fichier Excel du fournisseur.", exception);
        }

        Optional<FournisseurReponse> existing = fournisseurReponseRepository
                .findByFournisseurDemandeId(fournisseurDemandeId);
        FournisseurReponse reponse = existing
                .map(current -> fournisseurReponseRepository.findCompletById(current.getId())
                        .orElseThrow(() -> new IllegalStateException(
                                "La réponse fournisseur n'a pas pu être rechargée.")))
                .orElseGet(FournisseurReponse::new);
        if (existing.isPresent() && !"RECUE".equals(reponse.getStatut())) {
            throw new IllegalStateException("Une réponse déjà retenue ou rejetée ne peut pas être remplacée.");
        }
        reponse.setFournisseurDemande(fd);
        reponse.setPathDocument(nomFichier(fichierReponse, pathDocument));
        reponse.setStatut("RECUE");
        reponse.setDateValidite(reponseImport.dateValidite());
        reponse.setMontantTotal(BigDecimal.ZERO);

        if (existing.isPresent()) {
            reponse.getLignes().clear();
            fournisseurReponseRepository.saveAndFlush(reponse);
        }
        reponse = fournisseurReponseRepository.save(reponse);

        Map<Integer, LigneDemande> lignesParId = new HashMap<>();
        lignes.forEach(ligne -> lignesParId.put(ligne.getId(), ligne));
        Map<Integer, DetailFournisseurReponse> reponsesParLigne = new HashMap<>();
        for (FournisseurReponseExcelService.OffreLigne offre : reponseImport.lignes()) {
            LigneDemande ligne = lignesParId.get(offre.ligneDemandeId());
            DetailFournisseurReponse ligneReponse = new DetailFournisseurReponse();
            ligneReponse.setFournisseurReponse(reponse);
            ligneReponse.setLigneDemande(ligne);
            ligneReponse.setStatut("PROPOSE");
            ligneReponse.setQuantiteProposee(offre.quantiteProposee());
            ligneReponse.setPrixUnitaire(offre.prixUnitaire());
            ligneReponse.setDelaiLivraisonJours(offre.delaiLivraisonJours());
            ligneReponse.setPrixLivraison(offre.prixLivraison());
            ligneReponse = detailFournisseurReponseRepository.save(ligneReponse);
            reponse.getLignes().add(ligneReponse);
            reponsesParLigne.put(ligne.getId(), ligneReponse);
            reponse.setMontantTotal(reponse.getMontantTotal()
                    .add(offre.quantiteProposee().multiply(offre.prixUnitaire()))
                    .add(offre.prixLivraison()));
        }

        for (FournisseurReponseExcelService.ReponseCritere valeur : reponseImport.criteres()) {
            DetailFournisseurReponse ligneReponse = reponsesParLigne.get(valeur.ligneDemandeId());
            var critere = valeur.critereId() == null
                    ? critereRepository.findByLibelleIgnoreCase(valeur.critere())
                        .orElseGet(() -> {
                            entreprise.si.model.Critere nouveau = new entreprise.si.model.Critere();
                            nouveau.setLibelle(valeur.critere());
                            return critereRepository.save(nouveau);
                        })
                    : critereRepository.findById(valeur.critereId())
                        .orElseThrow(() -> new IllegalArgumentException(
                                "Critère du modèle introuvable : " + valeur.critereId()));
            FournisseurReponseCritere critereReponse = new FournisseurReponseCritere();
            critereReponse.setDetailFournisseurReponse(ligneReponse);
            critereReponse.setCritere(critere);
            critereReponse.setValeur(valeur.valeur());
            fournisseurReponseCritereRepository.save(critereReponse);
        }

        fd.setStatut("REPONDU");
        fournisseurDemandeRepository.save(fd);
        fournisseurReponseRepository.save(reponse);
        return reponse;
    }

    @Transactional
    public FournisseurReponse recevoirResponse(Integer fournisseurDemandeId,
                                               String pathDocument,
                                               Map<Integer, BigDecimal> prixUnitaires,
                                               Map<Integer, Integer> delais,
                                               Map<Integer, Map<Integer, String>> criteresProposes) {
        FournisseurDemande fd = fournisseurDemandeRepository.findCompletById(fournisseurDemandeId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Demande fournisseur introuvable : " + fournisseurDemandeId));
        if (prixUnitaires == null || prixUnitaires.isEmpty()) {
            throw new IllegalArgumentException("Saisissez au moins un prix unitaire.");
        }

        Optional<FournisseurReponse> existing =
                fournisseurReponseRepository.findByFournisseurDemandeId(fournisseurDemandeId);
        if (existing.isPresent() && !"RECUE".equals(existing.get().getStatut())) {
            throw new IllegalStateException("Une réponse déjà retenue ou rejetée ne peut pas être remplacée.");
        }

        FournisseurReponse reponse = existing
                .map(current -> fournisseurReponseRepository.findCompletById(current.getId())
                        .orElseThrow(() -> new IllegalStateException(
                                "La réponse fournisseur n'a pas pu être rechargée.")))
                .orElseGet(FournisseurReponse::new);
        reponse.setFournisseurDemande(fd);
        reponse.setPathDocument(pathDocument == null ? null : pathDocument.trim());
        reponse.setStatut("RECUE");
        reponse.setMontantTotal(BigDecimal.ZERO);

        if (existing.isPresent()) {
            reponse.getLignes().clear();
            fournisseurReponseRepository.saveAndFlush(reponse);
        }
        reponse = fournisseurReponseRepository.save(reponse);

        List<DetailFournisseurDemande> lignesAttendue = fd.getLignes();
        for (DetailFournisseurDemande detailDemande : lignesAttendue) {
            LigneDemande ligne = detailDemande.getLigneDemande();
            BigDecimal prix = prixUnitaires.get(ligne.getId());
            if (prix == null || prix.signum() < 0) {
                throw new IllegalArgumentException(
                        "Prix unitaire invalide pour " + ligne.getProduit().getLibelle());
            }
            Integer delai = delais == null ? null : delais.get(ligne.getId());
            if (delai != null && delai < 0) {
                throw new IllegalArgumentException(
                        "Délai invalide pour " + ligne.getProduit().getLibelle());
            }

            DetailFournisseurReponse ligneReponse = new DetailFournisseurReponse();
            ligneReponse.setFournisseurReponse(reponse);
            ligneReponse.setLigneDemande(ligne);
            ligneReponse.setStatut("PROPOSE");
            ligneReponse.setQuantiteProposee(BigDecimal.valueOf(ligne.getQuantite()));
            ligneReponse.setPrixUnitaire(prix);
            ligneReponse.setDelaiLivraisonJours(delai);
            ligneReponse.setPrixLivraison(BigDecimal.ZERO);
            ligneReponse = detailFournisseurReponseRepository.save(ligneReponse);
            reponse.getLignes().add(ligneReponse);

            reponse.setMontantTotal(reponse.getMontantTotal()
                    .add(ligneReponse.getQuantiteProposee()
                            .multiply(ligneReponse.getPrixUnitaire())));

            Map<Integer, String> criteresLigne =
                    criteresProposes == null ? Map.of() : criteresProposes.getOrDefault(ligne.getId(), Map.of());
            for (Map.Entry<Integer, String> critereValeur : criteresLigne.entrySet()) {
                String valeur = critereValeur.getValue();
                if (valeur == null || valeur.isBlank()) {
                    continue;
                }
                entreprise.si.model.Critere critere = critereRepository.findById(critereValeur.getKey())
                        .orElseThrow(() -> new IllegalArgumentException(
                                "Critère introuvable : " + critereValeur.getKey()));
                FournisseurReponseCritere critereReponse = new FournisseurReponseCritere();
                critereReponse.setDetailFournisseurReponse(ligneReponse);
                critereReponse.setCritere(critere);
                critereReponse.setValeur(valeur.trim());
                fournisseurReponseCritereRepository.save(critereReponse);
            }
        }

        fd.setStatut("REPONDU");
        fournisseurDemandeRepository.save(fd);
        return fournisseurReponseRepository.save(reponse);
    }

    @Transactional
    public FournisseurReponse validerResponse(Long reponseId, boolean retenue) {
        FournisseurReponse reponse = fournisseurReponseRepository.findCompletById(reponseId)
                .orElseThrow(() -> new IllegalArgumentException("Réponse introuvable : " + reponseId));
        reponse.setStatut(retenue ? "RETENUE" : "REJETEE");
        for (DetailFournisseurReponse ligne : reponse.getLignes()) {
            ligne.setStatut(retenue ? "RETENU" : "REJETE");
            detailFournisseurReponseRepository.save(ligne);
        }
        if (retenue) {
            reponse.getFournisseurDemande().setStatut("REPONDU");
        }
        return fournisseurReponseRepository.save(reponse);
    }

    private String nomFichier(MultipartFile fichier, String pathDocument) {
        if (pathDocument != null && !pathDocument.isBlank()) {
            return pathDocument.trim().substring(0, Math.min(pathDocument.trim().length(), 500));
        }
        String originalFilename = fichier.getOriginalFilename();
        if (originalFilename == null || originalFilename.isBlank()) {
            return "reponse-fournisseur.xlsx";
        }
        String normalized = originalFilename.replace('\\', '/');
        String filename = normalized.substring(normalized.lastIndexOf('/') + 1);
        return filename.substring(0, Math.min(filename.length(), 500));
    }
}
