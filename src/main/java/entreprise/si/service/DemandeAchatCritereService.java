package entreprise.si.service;

import entreprise.si.model.Critere;
import entreprise.si.model.DemandeAchatCritere;
import entreprise.si.model.LigneDemande;
import entreprise.si.repository.CritereRepository;
import entreprise.si.repository.DemandeAchatCritereRepository;
import entreprise.si.repository.LigneDemandeRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DemandeAchatCritereService {

    private final LigneDemandeRepository ligneDemandeRepository;
    private final CritereRepository critereRepository;
    private final DemandeAchatCritereRepository demandeAchatCritereRepository;

    public DemandeAchatCritereService(LigneDemandeRepository ligneDemandeRepository,
                                      CritereRepository critereRepository,
                                      DemandeAchatCritereRepository demandeAchatCritereRepository) {
        this.ligneDemandeRepository = ligneDemandeRepository;
        this.critereRepository = critereRepository;
        this.demandeAchatCritereRepository = demandeAchatCritereRepository;
    }

    public List<Critere> findAllCriteres() {
        return critereRepository.findAll();
    }

    @Transactional
    public Critere saveCritere(Critere critere) {
        if (critere.getLibelle() == null || critere.getLibelle().trim().isBlank()) {
            throw new IllegalArgumentException("Le libellé du critère est obligatoire.");
        }
        Critere existant = critereRepository.findByLibelleIgnoreCase(critere.getLibelle().trim())
                .orElse(null);
        if (existant != null && (critere.getId() == null || !existant.getId().equals(critere.getId()))) {
            throw new IllegalArgumentException("Ce libellé de critère existe déjà.");
        }
        critere.setLibelle(critere.getLibelle().trim());
        return critereRepository.save(critere);
    }

    public Critere findCritere(Integer id) {
        return critereRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Critère introuvable : " + id));
    }

    @Transactional
    public Critere modifierCritere(Integer id, String libelle) {
        Critere critere = findCritere(id);
        critere.setLibelle(libelle);
        return saveCritere(critere);
    }

    @Transactional
    public void supprimerCritereStandard(Integer id) {
        findCritere(id);
        critereRepository.deleteById(id);
    }

    @Transactional
    public Critere creerOuRecupererCritere(String libelle) {
        String libelleNormalise = libelle == null ? "" : libelle.trim();
        if (libelleNormalise.isBlank()) {
            throw new IllegalArgumentException("Le libellé du critère est obligatoire.");
        }
        return critereRepository.findByLibelleIgnoreCase(libelleNormalise)
                .orElseGet(() -> {
                    Critere critere = new Critere();
                    critere.setLibelle(libelleNormalise);
                    return critereRepository.save(critere);
                });
    }

    @Transactional
    public DemandeAchatCritere ajouterCritere(Integer ligneId, Integer critereId, String valeur) {
        LigneDemande ligne = ligneDemandeRepository.findCompleteById(ligneId)
                .orElseThrow(() -> new IllegalArgumentException("Ligne de demande introuvable : " + ligneId));
        verifierBrouillon(ligne);
        Critere critere = critereRepository.findById(critereId)
                .orElseThrow(() -> new IllegalArgumentException("Critère introuvable : " + critereId));
        if (valeur == null || valeur.isBlank()) {
            throw new IllegalArgumentException("La valeur du critère est obligatoire.");
        }

        DemandeAchatCritere lien = ligne.getCriteres().stream()
                .filter(dc -> dc.getCritere().getId().equals(critereId))
                .findFirst()
                .orElse(new DemandeAchatCritere());
        lien.setLigneDemande(ligne);
        lien.setCritere(critere);
        lien.setValeur(valeur.trim());
        return demandeAchatCritereRepository.save(lien);
    }

    @Transactional
    public DemandeAchatCritere modifierValeur(Integer critereDemandeId, String valeur) {
        if (valeur == null || valeur.isBlank()) {
            throw new IllegalArgumentException("La valeur du critère est obligatoire.");
        }
        DemandeAchatCritere lien = demandeAchatCritereRepository.findWithDemandeById(critereDemandeId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Critère de demande introuvable : " + critereDemandeId));
        verifierBrouillon(lien.getLigneDemande());
        lien.setValeur(valeur.trim());
        return demandeAchatCritereRepository.save(lien);
    }

    @Transactional
    public void supprimerCritere(Integer critereDemandeId) {
        DemandeAchatCritere lien = demandeAchatCritereRepository.findWithDemandeById(critereDemandeId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Critère de demande introuvable : " + critereDemandeId));
        verifierBrouillon(lien.getLigneDemande());
        demandeAchatCritereRepository.delete(lien);
    }

    public List<DemandeAchatCritere> findCriteresLigne(Integer ligneId) {
        return demandeAchatCritereRepository.findByLigneId(ligneId);
    }

    private void verifierBrouillon(LigneDemande ligne) {
        if (!"BROUILLON".equals(ligne.getDemandeAchat().getStatut())) {
            throw new IllegalStateException("Seule une demande BROUILLON peut être modifiée.");
        }
    }
}
