package entreprise.si.service;

import entreprise.si.model.StatutUtilisateur;
import entreprise.si.model.Utilisateur;
import entreprise.si.repository.StatutUtilisateurRepository;
import entreprise.si.repository.UtilisateurRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UtilisateurServiceTest {

    @Test
    void verifiesAndMigratesLegacyPlaintextPassword() {
        UtilisateurRepository utilisateurRepository = mock(UtilisateurRepository.class);
        StatutUtilisateurRepository statutRepository = mock(StatutUtilisateurRepository.class);
        UtilisateurService service = new UtilisateurService(utilisateurRepository, statutRepository);
        Utilisateur utilisateur = new Utilisateur();
        utilisateur.setMotDePasse("admin123");
        when(utilisateurRepository.save(any(Utilisateur.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        assertTrue(service.verifierMotDePasse("admin123", utilisateur));
        assertTrue(new BCryptPasswordEncoder().matches("admin123", utilisateur.getMotDePasse()));
        verify(utilisateurRepository).save(utilisateur);
    }

    @Test
    void rejectsWrongLegacyPasswordWithoutPersisting() {
        UtilisateurRepository utilisateurRepository = mock(UtilisateurRepository.class);
        StatutUtilisateurRepository statutRepository = mock(StatutUtilisateurRepository.class);
        UtilisateurService service = new UtilisateurService(utilisateurRepository, statutRepository);
        Utilisateur utilisateur = new Utilisateur();
        utilisateur.setMotDePasse("admin123");

        assertFalse(service.verifierMotDePasse("incorrect", utilisateur));
        org.mockito.Mockito.verifyNoInteractions(utilisateurRepository);
    }

    @Test
    void recognizesActiveStatusByLabel() {
        UtilisateurRepository utilisateurRepository = mock(UtilisateurRepository.class);
        StatutUtilisateurRepository statutRepository = mock(StatutUtilisateurRepository.class);
        UtilisateurService service = new UtilisateurService(utilisateurRepository, statutRepository);
        Utilisateur utilisateur = new Utilisateur();
        utilisateur.setStatutId(1);
        StatutUtilisateur statut = new StatutUtilisateur();
        statut.setLibelle("ACTIF");
        when(statutRepository.findById(1)).thenReturn(Optional.of(statut));

        assertTrue(service.estActif(utilisateur));
    }
}
