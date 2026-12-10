package entreprise.si.service;

import entreprise.si.model.DetailFournisseurDemande;
import entreprise.si.model.DetailFournisseurReponse;
import entreprise.si.model.Fournisseur;
import entreprise.si.model.FournisseurDemande;
import entreprise.si.model.FournisseurReponse;
import entreprise.si.model.LigneDemande;
import entreprise.si.model.DemandeAchat;
import entreprise.si.repository.DetailFournisseurDemandeRepository;
import entreprise.si.repository.DetailFournisseurReponseRepository;
import entreprise.si.repository.FournisseurDemandeRepository;
import entreprise.si.repository.FournisseurReponseRepository;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FournisseurDemandeService {

    private final FournisseurDemandeRepository fournisseurDemandeRepository;
    private final DetailFournisseurDemandeRepository detailFournisseurDemandeRepository;
    private final FournisseurReponseRepository fournisseurReponseRepository;
    private final DetailFournisseurReponseRepository detailFournisseurReponseRepository;
    private final EmailService emailService;
    private final DemandeAchatService demandeAchatService;

    public FournisseurDemandeService(FournisseurDemandeRepository fournisseurDemandeRepository,
                                     DetailFournisseurDemandeRepository detailFournisseurDemandeRepository,
                                     FournisseurReponseRepository fournisseurReponseRepository,
                                     DetailFournisseurReponseRepository detailFournisseurReponseRepository,
                                     EmailService emailService,
                                     DemandeAchatService demandeAchatService) {
        this.fournisseurDemandeRepository = fournisseurDemandeRepository;
        this.detailFournisseurDemandeRepository = detailFournisseurDemandeRepository;
        this.fournisseurReponseRepository = fournisseurReponseRepository;
        this.detailFournisseurReponseRepository = detailFournisseurReponseRepository;
        this.emailService = emailService;
        this.demandeAchatService = demandeAchatService;
    }

    public List<FournisseurDemande> findByDemande(Integer demandeId) {
        return fournisseurDemandeRepository.findByDemandeId(demandeId);
    }

    public Optional<FournisseurDemande> findById(Integer id) {
        return fournisseurDemandeRepository.findCompletById(id);
    }

    public Optional<FournisseurReponse> findResponseByDemandeFournisseur(Integer fournisseurDemandeId) {
        return fournisseurReponseRepository.findByFournisseurDemandeId(fournisseurDemandeId);
    }

    @Transactional
    public FournisseurDemande envoyer(Integer demandeId,
                                      Fournisseur fournisseur,
                                      List<LigneDemande> lignesSelectionnees) {
        DemandeAchat demande = demandeAchatService.getDemandeAvecLignes(demandeId)
                .orElseThrow(() -> new IllegalArgumentException("Demande introuvable : " + demandeId));
        if (!"VALIDEE_GESTIONNAIRE".equals(demande.getStatut())
                && !"ENVOYEE".equals(demande.getStatut())) {
            throw new IllegalStateException(
                    "La demande doit être validée par un gestionnaire avant l'envoi fournisseur.");
        }
        if (lignesSelectionnees == null || lignesSelectionnees.isEmpty()) {
            throw new IllegalArgumentException("Sélectionnez au moins une ligne de demande.");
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

        try {
            emailService.envoyerDemandeAchatFournisseur(
                    fournisseur, demande, lignesSelectionnees).get();
            fd.setStatut("ENVOYEE");
            fd.setDateEnvoi(LocalDateTime.now());
            demandeAchatService.changerStatut(demandeId, "ENVOYEE");
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            fd.setStatut("A_ENVOYER");
        } catch (ExecutionException exception) {
            fd.setStatut("A_ENVOYER");
        }
        return fournisseurDemandeRepository.save(fd);
    }

    @Transactional
    public FournisseurReponse recevoirResponse(Integer fournisseurDemandeId, String pathDocument) {
        FournisseurDemande fd = fournisseurDemandeRepository.findCompletById(fournisseurDemandeId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Demande fournisseur introuvable : " + fournisseurDemandeId));

        Optional<FournisseurReponse> existing = fournisseurReponseRepository
                .findByFournisseurDemandeId(fournisseurDemandeId);
        FournisseurReponse reponse = existing.orElseGet(FournisseurReponse::new);
        reponse.setFournisseurDemande(fd);
        reponse.setPathDocument(pathDocument);
        reponse.setStatut("RECUE");
        reponse = fournisseurReponseRepository.save(reponse);

        if (reponse.getLignes() == null) {
            reponse.setLignes(new ArrayList<>());
        }
        reponse.getLignes().clear();
        for (DetailFournisseurDemande detail : fd.getLignes()) {
            DetailFournisseurReponse ligneReponse = new DetailFournisseurReponse();
            ligneReponse.setFournisseurReponse(reponse);
            ligneReponse.setLigneDemande(detail.getLigneDemande());
            ligneReponse.setStatut("PROPOSE");
            reponse.getLignes().add(detailFournisseurReponseRepository.save(ligneReponse));
        }

        fd.setStatut("REPONDU");
        detailFournisseurDemandeRepository.flush();
        fournisseurDemandeRepository.save(fd);
        demandeAchatService.changerStatut(fd.getDemandeAchat().getId(), "EN_EVALUATION");
        return reponse;
    }

    @Transactional
    public FournisseurReponse validerResponse(Integer reponseId, boolean retenue) {
        FournisseurReponse reponse = fournisseurReponseRepository.findCompletById(reponseId)
                .orElseThrow(() -> new IllegalArgumentException("Réponse introuvable : " + reponseId));
        reponse.setStatut(retenue ? "RETENUE" : "REJETEE");
        for (DetailFournisseurReponse ligne : reponse.getLignes()) {
            ligne.setStatut(retenue ? "RETENU" : "REJETE");
            detailFournisseurReponseRepository.save(ligne);
        }
        if (retenue) {
            reponse.getFournisseurDemande().setStatut("REPONDU");
            demandeAchatService.changerStatut(
                    reponse.getFournisseurDemande().getDemandeAchat().getId(), "CLOTUREE");
        }
        return fournisseurReponseRepository.save(reponse);
    }
}
