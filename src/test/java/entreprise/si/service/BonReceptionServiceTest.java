package entreprise.si.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import entreprise.si.model.BonCommande;
import entreprise.si.model.BonLivraison;
import entreprise.si.model.BonReception;
import entreprise.si.model.Departement;
import entreprise.si.model.DetailBonCommande;
import entreprise.si.model.DetailBonLivraison;
import entreprise.si.model.DetailBonReception;
import entreprise.si.model.DetailMouvement;
import entreprise.si.model.Fournisseur;
import entreprise.si.model.Mouvement;
import entreprise.si.model.Produit;
import entreprise.si.model.Utilisateur;
import entreprise.si.repository.BonLivraisonRepository;
import entreprise.si.repository.BonCommandeRepository;
import entreprise.si.repository.BonReceptionRepository;
import entreprise.si.repository.DetailMouvementRepository;
import entreprise.si.repository.MouvementRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class BonReceptionServiceTest {

    @Test
    void receptionConformeGenereUneEntreeEtPasseLeMouvementEnValidation() {
        Fixture fixture = new Fixture();
        FixtureData data = fixture.data(new BigDecimal("4"), new BigDecimal("4"), null);
        fixture.preparerValidation(data);

        BonReception validee = fixture.service.valider(data.reception().getId(), data.utilisateur());

        assertEquals("CONFORME", validee.getStatut());
        assertEquals("ENTREE", fixture.mouvement.getType());
        assertEquals("VALIDE", fixture.mouvement.getStatut());
        assertEquals(data.commande().getDepartement(), fixture.mouvement.getDepartement());
        ArgumentCaptor<DetailMouvement> detailCaptor = ArgumentCaptor.forClass(DetailMouvement.class);
        verify(fixture.detailMouvementRepository).save(detailCaptor.capture());
        assertEquals(4, detailCaptor.getValue().getQuantite());
        verify(fixture.mouvementService).valider(55, data.utilisateur());
        verify(fixture.factureService).creerDepuisReception(data.reception().getId(), data.utilisateur());
        verify(fixture.bonCommandeService)
                .actualiserStatutApresReceptionOuRetour(data.commande().getId());
    }

    @Test
    void receptionPartielleNeMetEnStockQueLaQuantiteConforme() {
        Fixture fixture = new Fixture();
        FixtureData data = fixture.data(new BigDecimal("5"), new BigDecimal("2"), "Deux unités endommagées");
        fixture.preparerValidation(data);

        BonReception validee = fixture.service.valider(data.reception().getId(), data.utilisateur());

        assertEquals("PARTIELLEMENT_CONFORME", validee.getStatut());
        ArgumentCaptor<DetailMouvement> detailCaptor = ArgumentCaptor.forClass(DetailMouvement.class);
        verify(fixture.detailMouvementRepository).save(detailCaptor.capture());
        assertEquals(2, detailCaptor.getValue().getQuantite());
        verify(fixture.mouvementService).valider(55, data.utilisateur());
    }

    @Test
    void receptionEntierementRefuseeNeGenerePasDeMouvement() {
        Fixture fixture = new Fixture();
        FixtureData data = fixture.data(new BigDecimal("3"), BigDecimal.ZERO, "Lot non conforme");
        fixture.preparerValidation(data);

        BonReception validee = fixture.service.valider(data.reception().getId(), data.utilisateur());

        assertEquals("NON_CONFORME", validee.getStatut());
        verify(fixture.mouvementRepository, never()).save(any(Mouvement.class));
        verify(fixture.detailMouvementRepository, never()).save(any(DetailMouvement.class));
        verify(fixture.mouvementService, never()).valider(any(), any());
        verify(fixture.factureService, never()).creerDepuisReception(data.reception().getId(), data.utilisateur());
        verify(fixture.bonCommandeService)
                .actualiserStatutApresReceptionOuRetour(data.commande().getId());
    }

    @Test
    void refuseUneQuantiteConformeSuperieureALaQuantiteLivree() {
        Fixture fixture = new Fixture();
        FixtureData data = fixture.data(new BigDecimal("3"), new BigDecimal("4"), null);
        fixture.preparerValidation(data);

        assertThrows(IllegalStateException.class,
                () -> fixture.service.valider(data.reception().getId(), data.utilisateur()));
        verify(fixture.mouvementRepository, never()).save(any(Mouvement.class));
    }

    private static class Fixture {
        private final BonReceptionRepository bonReceptionRepository = mock(BonReceptionRepository.class);
        private final BonLivraisonRepository bonLivraisonRepository = mock(BonLivraisonRepository.class);
        private final BonCommandeRepository bonCommandeRepository = mock(BonCommandeRepository.class);
        private final MouvementRepository mouvementRepository = mock(MouvementRepository.class);
        private final DetailMouvementRepository detailMouvementRepository = mock(DetailMouvementRepository.class);
        private final MouvementService mouvementService = mock(MouvementService.class);
        private final FactureService factureService = mock(FactureService.class);
        private final BonCommandeService bonCommandeService = mock(BonCommandeService.class);
        private Mouvement mouvement;
        private final BonReceptionService service = new BonReceptionService(
                bonReceptionRepository,
                bonLivraisonRepository,
                bonCommandeRepository,
                mouvementRepository,
                detailMouvementRepository,
                mouvementService,
                factureService,
                bonCommandeService);

        private FixtureData data(BigDecimal quantiteLivree, BigDecimal quantiteRecu, String motif) {
            Produit produit = new Produit();
            produit.setId(30);
            produit.setLibelle("Papier");
            Departement departement = new Departement();
            departement.setId(4);
            BonCommande commande = new BonCommande();
            commande.setId(88L);
            commande.setDepartement(departement);
            commande.setFournisseur(new Fournisseur());
            DetailBonCommande detailCommande = new DetailBonCommande();
            detailCommande.setId(100L);
            detailCommande.setBonCommande(commande);
            detailCommande.setProduit(produit);
            detailCommande.setQuantiteCommandee(quantiteLivree);
            commande.getDetails().add(detailCommande);
            BonLivraison livraison = new BonLivraison();
            livraison.setId(20L);
            livraison.setReference("BL-2026-0020");
            livraison.setBonCommande(commande);
            livraison.setStatut("VALIDE");
            livraison.setDateLivraison(LocalDate.now());
            DetailBonLivraison detailLivraison = new DetailBonLivraison();
            detailLivraison.setBonLivraison(livraison);
            detailLivraison.setDetailBonCommande(detailCommande);
            detailLivraison.setProduit(produit);
            detailLivraison.setQuantiteLivree(quantiteLivree);
            livraison.getDetails().add(detailLivraison);
            BonReception reception = new BonReception();
            reception.setId(40L);
            reception.setBonLivraison(livraison);
            reception.setStatut("BROUILLON");
            DetailBonReception detailReception = new DetailBonReception();
            detailReception.setBonReception(reception);
            detailReception.setProduit(produit);
            detailReception.setQuantiteRecu(quantiteRecu);
            detailReception.setMotifDetail(motif);
            reception.getDetails().add(detailReception);
            return new FixtureData(commande, livraison, reception, new Utilisateur());
        }

        private void preparerValidation(FixtureData data) {
            when(mouvementRepository.save(any(Mouvement.class))).thenAnswer(invocation -> {
                mouvement = invocation.getArgument(0);
                mouvement.setId(55);
                return mouvement;
            });
            when(mouvementService.valider(any(), any())).thenAnswer(invocation -> {
                mouvement.setStatut("VALIDE");
                return mouvement;
            });
            when(bonReceptionRepository.findCompletById(data.reception().getId()))
                    .thenReturn(Optional.of(data.reception()));
            when(bonLivraisonRepository.findByIdForUpdate(data.livraison().getId()))
                    .thenReturn(Optional.of(data.livraison()));
            when(bonCommandeRepository.findByIdForUpdate(data.commande().getId()))
                    .thenReturn(Optional.of(data.commande()));
            when(bonLivraisonRepository.findCompletById(data.livraison().getId()))
                    .thenReturn(Optional.of(data.livraison()));
            when(bonReceptionRepository.findByIdForUpdate(data.reception().getId()))
                    .thenReturn(Optional.of(data.reception()));
            when(bonReceptionRepository.saveAndFlush(any(BonReception.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));
        }
    }

    private record FixtureData(
            BonCommande commande,
            BonLivraison livraison,
            BonReception reception,
            Utilisateur utilisateur) {
    }
}
