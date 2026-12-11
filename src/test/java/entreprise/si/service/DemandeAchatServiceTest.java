package entreprise.si.service;

import entreprise.si.model.DemandeAchat;
import entreprise.si.model.Departement;
import entreprise.si.model.Historique;
import entreprise.si.model.LigneDemande;
import entreprise.si.model.Produit;
import entreprise.si.model.Role;
import entreprise.si.model.Utilisateur;
import entreprise.si.repository.DemandeAchatRepository;
import entreprise.si.repository.HistoriqueRepository;
import entreprise.si.repository.StockRepository;
import entreprise.si.repository.UtilisateurRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DemandeAchatServiceTest {

    @Test
    void creationForceLeStatutBrouillon() {
        Fixture fixture = fixture("BROUILLON", "UTILISATEUR");
        DemandeAchat nouvelleDemande = new DemandeAchat();
        nouvelleDemande.setStatut("VALIDEE");
        when(fixture.demandeAchatRepository.save(any(DemandeAchat.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        DemandeAchat result = fixture.service.save(nouvelleDemande);

        assertEquals("BROUILLON", result.getStatut());
    }

    @Test
    void managerValideUnBrouillonEtLaTransitionEstTracee() {
        Fixture fixture = fixture("BROUILLON", "GESTIONNAIRE");
        when(fixture.demandeAchatRepository.findByIdForUpdate(3)).thenReturn(Optional.of(fixture.demande));
        when(fixture.utilisateurRepository.findById(20)).thenReturn(Optional.of(fixture.acteur));
        when(fixture.demandeAchatRepository.save(any(DemandeAchat.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        DemandeAchat result = fixture.service.validerParGestionnaire(3, 20);

        assertEquals("VALIDEE", result.getStatut());
        org.mockito.ArgumentCaptor<Historique> historique =
                org.mockito.ArgumentCaptor.forClass(Historique.class);
        verify(fixture.historiqueRepository).save(historique.capture());
        assertEquals(20, historique.getValue().getUtilisateur().getId());
        assertEquals("VALIDATION_DEMANDE", historique.getValue().getTypeMouvement());
    }

    @Test
    void nonManagerNePeutPasValider() {
        Fixture fixture = fixture("BROUILLON", "UTILISATEUR");
        when(fixture.demandeAchatRepository.findByIdForUpdate(3)).thenReturn(Optional.of(fixture.demande));
        when(fixture.utilisateurRepository.findById(20)).thenReturn(Optional.of(fixture.acteur));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> fixture.service.validerParGestionnaire(3, 20));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        assertEquals("BROUILLON", fixture.demande.getStatut());
        verify(fixture.demandeAchatRepository, never()).save(any(DemandeAchat.class));
    }

    @Test
    void proprietairePeutAnnulerSonBrouillon() {
        Fixture fixture = fixture("BROUILLON", "UTILISATEUR");
        fixture.acteur.setId(10);
        when(fixture.demandeAchatRepository.findByIdForUpdate(3)).thenReturn(Optional.of(fixture.demande));
        when(fixture.utilisateurRepository.findById(10)).thenReturn(Optional.of(fixture.acteur));
        when(fixture.demandeAchatRepository.save(any(DemandeAchat.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        DemandeAchat result = fixture.service.annuler(3, 10);

        assertEquals("ANNULEE", result.getStatut());
        verify(fixture.historiqueRepository).save(any(Historique.class));
    }

    @Test
    void statutFinalNePeutPlusEtreModifie() {
        Fixture fixture = fixture("VALIDEE", "UTILISATEUR");
        fixture.acteur.setId(10);
        when(fixture.demandeAchatRepository.findByIdForUpdate(3)).thenReturn(Optional.of(fixture.demande));
        when(fixture.utilisateurRepository.findById(10)).thenReturn(Optional.of(fixture.acteur));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class, () -> fixture.service.annuler(3, 10));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        assertEquals("VALIDEE", fixture.demande.getStatut());
        verify(fixture.demandeAchatRepository, never()).save(any(DemandeAchat.class));
    }

    private Fixture fixture(String status, String roleName) {
        DemandeAchatRepository demandeAchatRepository = mock(DemandeAchatRepository.class);
        StockRepository stockRepository = mock(StockRepository.class);
        UtilisateurRepository utilisateurRepository = mock(UtilisateurRepository.class);
        HistoriqueRepository historiqueRepository = mock(HistoriqueRepository.class);

        Utilisateur auteur = new Utilisateur();
        auteur.setId(10);
        Utilisateur acteur = new Utilisateur();
        acteur.setId(20);
        Role role = new Role();
        role.setLibelle(roleName);
        acteur.setRole(role);

        Departement departement = new Departement();
        Produit produit = new Produit();
        LigneDemande ligne = new LigneDemande();
        ligne.setProduit(produit);
        ligne.setQuantite(2);

        DemandeAchat demande = new DemandeAchat();
        demande.setId(3);
        demande.setStatut(status);
        demande.setDepartement(departement);
        demande.setUtilisateur(auteur);
        demande.setLignes(new ArrayList<>(List.of(ligne)));

        when(demandeAchatRepository.findAvecLignesById(3)).thenReturn(Optional.of(demande));
        DemandeAchatService service = new DemandeAchatService(
                demandeAchatRepository,
                stockRepository,
                utilisateurRepository,
                historiqueRepository);
        return new Fixture(
                service,
                demandeAchatRepository,
                utilisateurRepository,
                historiqueRepository,
                demande,
                acteur);
    }

    private record Fixture(
            DemandeAchatService service,
            DemandeAchatRepository demandeAchatRepository,
            UtilisateurRepository utilisateurRepository,
            HistoriqueRepository historiqueRepository,
            DemandeAchat demande,
            Utilisateur acteur) {
    }
}
