package entreprise.si.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import entreprise.si.model.DemandeAchat;
import entreprise.si.model.Fournisseur;
import entreprise.si.model.FournisseurDemande;
import entreprise.si.model.LigneDemande;
import entreprise.si.model.Produit;
import entreprise.si.repository.CritereRepository;
import entreprise.si.repository.DemandeAchatCritereRepository;
import entreprise.si.repository.DetailFournisseurDemandeRepository;
import entreprise.si.repository.DetailFournisseurReponseRepository;
import entreprise.si.repository.FournisseurDemandeRepository;
import entreprise.si.repository.FournisseurReponseCritereRepository;
import entreprise.si.repository.FournisseurReponseRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

class FournisseurDemandeAsyncTest {

    @Test
    void continueLaDemandeEtMarqueEchecSiLeCourrielEchoue() {
        Fixture fixture = fixture(new CompletableFuture<>());
        TransactionSynchronizationManager.initSynchronization();
        try {
            FournisseurDemande created = fixture.service.envoyer(
                    42, fixture.fournisseur, List.of(fixture.ligne));

            assertEquals("EN_COURS", created.getStatut());
            verify(fixture.emailService, never()).envoyerDemandeAchatFournisseur(
                    any(), any(), any(), any(), any());

            afterCommit();
            fixture.future.completeExceptionally(new IllegalStateException("SMTP indisponible"));

            verify(fixture.repository).finaliserEnvoi(100, "ECHEC", null);
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void marqueEnvoyeeApresSuccesDuCourriel() {
        Fixture fixture = fixture(CompletableFuture.completedFuture(null));
        TransactionSynchronizationManager.initSynchronization();
        try {
            fixture.service.envoyer(42, fixture.fournisseur, List.of(fixture.ligne));

            afterCommit();

            org.mockito.ArgumentCaptor<LocalDateTime> date =
                    org.mockito.ArgumentCaptor.forClass(LocalDateTime.class);
            verify(fixture.repository).finaliserEnvoi(eq(100), eq("ENVOYEE"), date.capture());
            org.junit.jupiter.api.Assertions.assertNotNull(date.getValue());
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void neCreePasUnSecondEnvoiPourLeMemeFournisseurEtLaMemeDemande() {
        Fixture fixture = fixture(CompletableFuture.completedFuture(null));
        FournisseurDemande existing = new FournisseurDemande();
        existing.setId(100);
        when(fixture.repository.findByDemandeAchatIdAndFournisseurId(42, 7))
                .thenReturn(Optional.of(existing));

        FournisseurDemande result = fixture.service.envoyer(
                42, fixture.fournisseur, List.of(fixture.ligne));

        assertEquals(100, result.getId());
        verify(fixture.repository, never()).save(any(FournisseurDemande.class));
        verify(fixture.emailService, never()).envoyerDemandeAchatFournisseur(
                any(), any(), any(), any(), any());
    }

    private Fixture fixture(CompletableFuture<Void> emailFuture) {
        FournisseurDemandeRepository repository = mock(FournisseurDemandeRepository.class);
        DetailFournisseurDemandeRepository detailDemandeRepository =
                mock(DetailFournisseurDemandeRepository.class);
        FournisseurReponseRepository reponseRepository = mock(FournisseurReponseRepository.class);
        DetailFournisseurReponseRepository detailReponseRepository =
                mock(DetailFournisseurReponseRepository.class);
        FournisseurReponseCritereRepository reponseCritereRepository =
                mock(FournisseurReponseCritereRepository.class);
        DemandeAchatCritereRepository demandeCritereRepository =
                mock(DemandeAchatCritereRepository.class);
        CritereRepository critereRepository = mock(CritereRepository.class);
        EmailService emailService = mock(EmailService.class);
        DemandeAchatService demandeAchatService = mock(DemandeAchatService.class);
        FournisseurReponseExcelService excelService = mock(FournisseurReponseExcelService.class);

        when(repository.save(any(FournisseurDemande.class))).thenAnswer(invocation -> {
            FournisseurDemande demandeFournisseur = invocation.getArgument(0);
            demandeFournisseur.setId(100);
            return demandeFournisseur;
        });
        when(detailDemandeRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(repository.finaliserEnvoi(eq(100), any(), any())).thenReturn(1);
        when(emailService.envoyerDemandeAchatFournisseur(
                any(), any(), any(), any(), any())).thenReturn(emailFuture);

        DemandeAchat demande = new DemandeAchat();
        demande.setId(42);
        demande.setMotif("Fournitures");
        demande.setStatut("VALIDEE");
        when(demandeAchatService.getDemandeAvecLignes(42)).thenReturn(Optional.of(demande));

        Produit produit = new Produit();
        produit.setLibelle("Ramette A4");
        LigneDemande ligne = new LigneDemande();
        ligne.setId(12);
        ligne.setProduit(produit);
        ligne.setQuantite(5);
        when(demandeCritereRepository.findByLigneId(12)).thenReturn(List.of());
        when(excelService.generer(42, "Fournitures", List.of(ligne), List.of()))
                .thenReturn(new byte[] {1});

        Fournisseur fournisseur = new Fournisseur();
        fournisseur.setId(7);
        fournisseur.setEmail("fournisseur@example.test");
        FournisseurDemandeService service = new FournisseurDemandeService(
                repository,
                detailDemandeRepository,
                reponseRepository,
                detailReponseRepository,
                reponseCritereRepository,
                demandeCritereRepository,
                critereRepository,
                emailService,
                demandeAchatService,
                excelService);
        return new Fixture(service, repository, emailService, fournisseur, ligne, emailFuture);
    }

    private void afterCommit() {
        TransactionSynchronizationManager.getSynchronizations()
                .forEach(TransactionSynchronization::afterCommit);
    }

    private record Fixture(
            FournisseurDemandeService service,
            FournisseurDemandeRepository repository,
            EmailService emailService,
            Fournisseur fournisseur,
            LigneDemande ligne,
            CompletableFuture<Void> future) {
    }
}
