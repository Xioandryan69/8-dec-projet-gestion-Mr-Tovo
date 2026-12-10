package entreprise.si.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import entreprise.si.model.Critere;
import entreprise.si.repository.CritereRepository;
import entreprise.si.repository.DemandeAchatCritereRepository;
import entreprise.si.repository.LigneDemandeRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CritereServiceTest {

    private CritereRepository critereRepository;
    private DemandeAchatCritereService service;

    @BeforeEach
    void setUp() {
        critereRepository = mock(CritereRepository.class);
        service = new DemandeAchatCritereService(
                mock(LigneDemandeRepository.class),
                critereRepository,
                mock(DemandeAchatCritereRepository.class));
    }

    @Test
    void creerUnCritereAvecLibelleNormalise() {
        Critere sauvegarde = new Critere();
        sauvegarde.setId(3);
        sauvegarde.setLibelle("Prix unitaire");

        when(critereRepository.findByLibelleIgnoreCase("Prix unitaire")).thenReturn(Optional.empty());
        when(critereRepository.save(any(Critere.class))).thenReturn(sauvegarde);

        Critere resultat = service.saveCritere(sauvegarde);

        assertEquals("Prix unitaire", resultat.getLibelle());
        verify(critereRepository).save(any(Critere.class));
    }

    @Test
    void refuseUnLibelleVide() {
        Critere critere = new Critere();
        critere.setLibelle("   ");

        assertThrows(IllegalArgumentException.class, () -> service.saveCritere(critere));
    }

    @Test
    void modifierUnCritereExistant() {
        Critere critere = new Critere();
        critere.setId(4);
        critere.setLibelle("Ancien");

        when(critereRepository.findById(4)).thenReturn(Optional.of(critere));
        when(critereRepository.findByLibelleIgnoreCase("Nouveau")).thenReturn(Optional.empty());
        when(critereRepository.save(any(Critere.class))).thenReturn(critere);

        Critere resultat = service.modifierCritere(4, "Nouveau");

        assertEquals("Nouveau", resultat.getLibelle());
        verify(critereRepository).save(critere);
    }
}
