package entreprise.si.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import entreprise.si.dto.CritereOptionDTO;
import entreprise.si.ia.GroqComparaisonService;
import entreprise.si.model.FournisseurComparaisonIA;
import entreprise.si.model.Fournisseur;
import entreprise.si.model.FournisseurDemande;
import entreprise.si.model.FournisseurReponse;
import entreprise.si.repository.FournisseurComparaisonIARepository;
import entreprise.si.repository.FournisseurReponseRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class FournisseurComparaisonIAServiceTest {

    @Test
    void classeSelonLeResultatGroqEtEnregistreLaSelection() {
        Fixture fixture = fixture();
        when(fixture.groqService.analyser(any())).thenReturn(new GroqComparaisonService.ResultatComparaison(
                "Les offres sont comparées selon la garantie.",
                List.of(
                        resultat("F2", 1, 94.0, 21, 95.0),
                        resultat("F1", 2, 77.0, 21, 80.0))));
        when(fixture.repository.saveAndFlush(any(FournisseurComparaisonIA.class)))
                .thenAnswer(invocation -> {
                    FournisseurComparaisonIA analyse = invocation.getArgument(0);
                    analyse.setId(9L);
                    analyse.setDateAnalyse(LocalDateTime.of(2026, 12, 10, 10, 0));
                    return analyse;
                });

        var result = fixture.service.analyser(2, List.of(21));

        assertEquals(9L, result.id());
        assertEquals(List.of(21), result.criteresSelectionnes());
        assertEquals(Integer.valueOf(200), result.resultats().getFirst().getFournisseurId());
        assertEquals(Long.valueOf(200), result.resultats().getFirst().getReponseId());
        assertEquals("RECUE", result.resultats().getFirst().getReponseStatut());
        assertEquals("Fournisseur confidentiel B", result.resultats().getFirst().getNomFournisseur());
        assertEquals("Garantie", result.resultats().getFirst().getCriteres().getFirst().libelle());
        assertEquals(94.0, result.resultats().getFirst().getScoreTotal());

        ArgumentCaptor<String> donnees = ArgumentCaptor.forClass(String.class);
        verify(fixture.groqService).analyser(donnees.capture());
        assertTrue(donnees.getValue().contains("F1"));
        assertFalse(donnees.getValue().contains("Fournisseur confidentiel"));
        ArgumentCaptor<FournisseurComparaisonIA> analyse =
                ArgumentCaptor.forClass(FournisseurComparaisonIA.class);
        verify(fixture.repository).saveAndFlush(analyse.capture());
        assertEquals("[21]", analyse.getValue().getCriteresSelectionnes());
        assertTrue(analyse.getValue().getResultatJson().contains("Fournisseur confidentiel B"));
        assertEquals("llama-test", analyse.getValue().getModele());

        Fournisseur fournisseur = new Fournisseur();
        fournisseur.setId(200);
        FournisseurDemande sollicitation = new FournisseurDemande();
        sollicitation.setFournisseur(fournisseur);
        FournisseurReponse reponseRetenue = new FournisseurReponse();
        reponseRetenue.setId(900L);
        reponseRetenue.setStatut("RETENUE");
        reponseRetenue.setFournisseurDemande(sollicitation);
        when(fixture.repository.findTopByDemandeAchatIdOrderByDateAnalyseDesc(2))
                .thenReturn(Optional.of(analyse.getValue()));
        when(fixture.fournisseurReponseRepository.findByDemandeIdAvecLignes(2))
                .thenReturn(List.of(reponseRetenue));

        var analyseActualisee = fixture.service.trouverAnalyse(2, null).orElseThrow();
        assertEquals(Long.valueOf(900), analyseActualisee.resultats().getFirst().getReponseId());
        assertEquals("RETENUE", analyseActualisee.resultats().getFirst().getReponseStatut());
    }

    @Test
    void refuseUneReponseGroqQuiOmetUnCritere() {
        Fixture fixture = fixture();
        when(fixture.groqService.analyser(any())).thenReturn(new GroqComparaisonService.ResultatComparaison(
                "Résumé",
                List.of(
                        new GroqComparaisonService.ResultatFournisseur(
                                "F1", 1, 80.0, "Offre A", List.of(), List.of(), List.of()),
                        resultat("F2", 2, 70.0, 21, 70.0))));

        assertThrows(IllegalStateException.class, () -> fixture.service.analyser(2, List.of(21)));
        verify(fixture.repository, never()).saveAndFlush(any(FournisseurComparaisonIA.class));
    }

    @Test
    void inclutLeJsonEnvoyeQuandGroqRetourneUnScoreInvalide() {
        Fixture fixture = fixture();
        when(fixture.groqService.analyser(any())).thenReturn(new GroqComparaisonService.ResultatComparaison(
                "Résumé",
                List.of(
                        resultat("F1", 1, 101.0, 21, 70.0),
                        resultat("F2", 2, 70.0, 21, 70.0))));

        ErreurValidationGroqException exception = assertThrows(
                ErreurValidationGroqException.class,
                () -> fixture.service.analyser(2, List.of(21)));

        assertEquals("Groq a retourné un classement ou un score invalide.", exception.getMessage());
        assertTrue(exception.getJsonEnvoye().contains("\"reference\":\"F1\""));
        assertFalse(exception.getJsonEnvoye().contains("Fournisseur confidentiel"));
        verify(fixture.repository, never()).saveAndFlush(any(FournisseurComparaisonIA.class));
    }

    private Fixture fixture() {
        FournisseurComparaisonDataService dataService = mock(FournisseurComparaisonDataService.class);
        GroqComparaisonService groqService = mock(GroqComparaisonService.class);
        FournisseurComparaisonIARepository repository = mock(FournisseurComparaisonIARepository.class);
        FournisseurReponseRepository fournisseurReponseRepository = mock(FournisseurReponseRepository.class);
        when(groqService.modeleConfigure()).thenReturn("llama-test");
        when(dataService.charger(2, List.of(21))).thenReturn(new FournisseurComparaisonDataService.DonneesComparaison(
                List.of(new CritereOptionDTO(21, "Garantie", List.of("Ordinateur : 2 ans"))),
                List.of(
                        offre(100, "Fournisseur confidentiel A"),
                        offre(200, "Fournisseur confidentiel B"))));
        return new Fixture(
                new FournisseurComparaisonIAService(
                        dataService, groqService, repository, fournisseurReponseRepository),
                groqService,
                repository,
                fournisseurReponseRepository);
    }

    private FournisseurComparaisonDataService.OffreFournisseur offre(Integer id, String nom) {
        return new FournisseurComparaisonDataService.OffreFournisseur(
                id,
                nom,
                (long) id,
                "RECUE",
                new BigDecimal("100.00"),
                true,
                false,
                List.of(new FournisseurComparaisonDataService.LigneOffre(
                        "Ordinateur",
                        1,
                        BigDecimal.ONE,
                        new BigDecimal("100.00"),
                        BigDecimal.ZERO,
                        4,
                        List.of(new FournisseurComparaisonDataService.CritereOffre(
                                21, "Garantie", "2 ans", "2 ans")))));
    }

    private GroqComparaisonService.ResultatFournisseur resultat(
            String reference, int rank, double score, int criterionId, double criterionScore) {
        return new GroqComparaisonService.ResultatFournisseur(
                reference,
                rank,
                score,
                "Offre comparable selon la garantie.",
                List.of(new GroqComparaisonService.ResultatCritere(
                        criterionId, criterionScore, "La durée proposée correspond à la demande.")),
                List.of("Garantie répond à la demande."),
                List.of());
    }

    private record Fixture(
            FournisseurComparaisonIAService service,
            GroqComparaisonService groqService,
            FournisseurComparaisonIARepository repository,
            FournisseurReponseRepository fournisseurReponseRepository) {
    }
}
