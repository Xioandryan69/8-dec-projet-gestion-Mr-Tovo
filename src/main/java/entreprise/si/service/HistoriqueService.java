package entreprise.si.service;

import entreprise.si.model.DemandeAchat;
import entreprise.si.model.Historique;
import entreprise.si.model.LigneDemande;
import entreprise.si.repository.HistoriqueRepository;
import org.springframework.stereotype.Service;

@Service
public class HistoriqueService {

    private final HistoriqueRepository historiqueRepository;

    public HistoriqueService(HistoriqueRepository historiqueRepository) {
        this.historiqueRepository = historiqueRepository;
    }

    public void tracerTransition(DemandeAchat demande, String ancienStatut, String nouveauStatut) {
        if (demande.getLignes().isEmpty()) {
            throw new IllegalStateException("Impossible de tracer une demande sans ligne.");
        }
        for (LigneDemande ligne : demande.getLignes()) {
            Historique historique = new Historique();
            historique.setProduit(ligne.getProduit());
            historique.setDepartement(demande.getDepartement());
            historique.setUtilisateur(demande.getUtilisateur());
            historique.setTypeMouvement("DEMANDE_ACHAT");
            historique.setQuantite(ligne.getQuantiteDemandee());
            String transition = ancienStatut == null
                    ? "création -> " + nouveauStatut
                    : ancienStatut + " -> " + nouveauStatut;
            historique.setMotif("Demande " + demande.getReference() + " : " + transition);
            historiqueRepository.save(historique);
        }
    }
}
