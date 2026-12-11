package entreprise.si.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import entreprise.si.dto.BonRetourForm;
import entreprise.si.model.BonCommande;
import entreprise.si.model.BonLivraison;
import entreprise.si.model.BonReception;
import entreprise.si.model.BonRetour;
import entreprise.si.model.Departement;
import entreprise.si.model.DetailBonCommande;
import entreprise.si.model.DetailBonLivraison;
import entreprise.si.model.DetailBonReception;
import entreprise.si.model.DetailBonRetour;
import entreprise.si.model.DetailMouvement;
import entreprise.si.model.Fournisseur;
import entreprise.si.model.Historique;
import entreprise.si.model.Mouvement;
import entreprise.si.model.Produit;
import entreprise.si.model.Stock;
import entreprise.si.model.Utilisateur;
import entreprise.si.repository.BonLivraisonRepository;
import entreprise.si.repository.BonCommandeRepository;
import entreprise.si.repository.BonReceptionRepository;
import entreprise.si.repository.BonRetourRepository;
import entreprise.si.repository.DetailMouvementRepository;
import entreprise.si.repository.HistoriqueRepository;
import entreprise.si.repository.MouvementRepository;
import entreprise.si.repository.StockRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class BonRetourServiceTest {

    @Test
    void preRemplitLesQuantitesRefuseesAuControleReception() {
        Fixture fixture = new Fixture();
        BonRetourForm form = new BonRetourForm();
        form.setBonLivraisonId(10L);
        form.setBonReceptionId(30L);

        BonRetourService.BonRetourFormulaire formulaire = fixture.service.preparerFormulaire(form);

        assertEquals(new BigDecimal("3"), formulaire.form().getLignes().getFirst().getQuantiteRetournee());
        assertEquals(new BigDecimal("3"), formulaire.form().getLignes().getFirst().getQuantiteDisponible());
        assertEquals(new BigDecimal("2"), formulaire.form().getLignes().getFirst().getQuantiteRecue());
    }

    @Test
    void enregistreUnRetourAuControleSansCreerDeSortieStock() {
        Fixture fixture = new Fixture();
        BonRetourForm form = fixture.formulaire(30L, new BigDecimal("3"));

        BonRetour retour = fixture.service.creerDepuisLivraisonOuReception(
                10L, 30L, form, fixture.utilisateur);

        assertEquals("BROUILLON", retour.getStatut());
        assertEquals(fixture.reception, retour.getBonReception());
        assertEquals(new BigDecimal("3"), retour.getDetails().getFirst().getQuantiteRetournee());
        verify(fixture.mouvementRepository, never()).save(any(Mouvement.class));
    }

    @Test
    void retourApresStockGenereUneSortieEtPasseParLeServiceDeMouvement() {
        Fixture fixture = new Fixture();
        BonRetour retour = fixture.retour(91L, null, new BigDecimal("2"));
        fixture.preparerValidation(retour);
        when(fixture.mouvementRepository.save(any(Mouvement.class))).thenAnswer(invocation -> {
            Mouvement mouvement = invocation.getArgument(0);
            mouvement.setId(55);
            return mouvement;
        });

        BonRetour valide = fixture.service.valider(retour.getId(), fixture.utilisateur);

        assertEquals("VALIDE", valide.getStatut());
        ArgumentCaptor<Mouvement> mouvementCaptor = ArgumentCaptor.forClass(Mouvement.class);
        verify(fixture.mouvementRepository).save(mouvementCaptor.capture());
        assertEquals("SORTIE", mouvementCaptor.getValue().getType());
        assertEquals("RETOUR_FOURNISSEUR", mouvementCaptor.getValue().getMotif());
        ArgumentCaptor<DetailMouvement> detailCaptor = ArgumentCaptor.forClass(DetailMouvement.class);
        verify(fixture.detailMouvementRepository).save(detailCaptor.capture());
        assertEquals(2, detailCaptor.getValue().getQuantite());
        verify(fixture.mouvementService).valider(55, fixture.utilisateur);
        verify(fixture.historiqueRepository, never()).save(any(Historique.class));
        verify(fixture.bonCommandeService).actualiserStatutApresReceptionOuRetour(8L);
    }

    @Test
    void retourAuControleTraceUnHistoriqueSansDecrementerLeStock() {
        Fixture fixture = new Fixture();
        BonRetour retour = fixture.retour(92L, fixture.reception, new BigDecimal("3"));
        fixture.preparerValidation(retour);
        Stock stock = new Stock();
        stock.setQuantite(7);
        when(fixture.stockRepository.findByProduitIdAndDepartementIdForUpdate(21, 4))
                .thenReturn(Optional.of(stock));

        BonRetour valide = fixture.service.valider(retour.getId(), fixture.utilisateur);

        assertEquals("VALIDE", valide.getStatut());
        assertEquals(7, stock.getQuantite());
        ArgumentCaptor<Historique> historiqueCaptor = ArgumentCaptor.forClass(Historique.class);
        verify(fixture.historiqueRepository).save(historiqueCaptor.capture());
        assertEquals("RETOUR_FOURNISSEUR", historiqueCaptor.getValue().getTypeMouvement());
        assertEquals(3, historiqueCaptor.getValue().getQuantite());
        assertEquals(7, historiqueCaptor.getValue().getAncienneQuantite());
        assertEquals(7, historiqueCaptor.getValue().getNouvelleQuantite());
        verify(fixture.mouvementRepository, never()).save(any(Mouvement.class));
        verify(fixture.mouvementService, never()).valider(any(), any());
    }

    @Test
    void refuseUnCumulSuperieurAuxQuantitesLivrees() {
        Fixture fixture = new Fixture();
        BonRetour precedent = fixture.retour(80L, null, new BigDecimal("4"));
        when(fixture.bonRetourRepository.findByBonLivraisonIdComplets(10L))
                .thenReturn(List.of(precedent));

        assertThrows(IllegalArgumentException.class, () -> fixture.service.creerDepuisLivraisonOuReception(
                10L, null, fixture.formulaire(null, new BigDecimal("2")), fixture.utilisateur));
    }

    @Test
    void refuseUnRetourAuControleSuperieurAuxQuantitesRefusees() {
        Fixture fixture = new Fixture();

        assertThrows(IllegalArgumentException.class, () -> fixture.service.creerDepuisLivraisonOuReception(
                10L, 30L, fixture.formulaire(30L, new BigDecimal("4")), fixture.utilisateur));
    }

    @Test
    void refuseUnRetourApresStockSuperieurAuxQuantitesEntrees() {
        Fixture fixture = new Fixture();

        assertThrows(IllegalArgumentException.class, () -> fixture.service.creerDepuisLivraisonOuReception(
                10L, null, fixture.formulaire(null, new BigDecimal("3")), fixture.utilisateur));
    }

    @Test
    void envoieLeBonPuisAutoriseSaCloture() {
        Fixture fixture = new Fixture();
        BonRetour retour = fixture.retour(93L, null, new BigDecimal("2"));
        retour.setStatut("VALIDE");
        when(fixture.bonRetourRepository.findByIdForUpdate(93L)).thenReturn(Optional.of(retour));
        when(fixture.bonRetourRepository.findCompletById(93L)).thenReturn(Optional.of(retour));
        when(fixture.bonRetourRepository.save(any(BonRetour.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        assertEquals("ENVOYE", fixture.service.envoyerEmail(93L).getStatut());
        verify(fixture.notificationRetourService).envoyer(retour);
        assertEquals("CLOTURE", fixture.service.cloturer(93L).getStatut());
    }

    private static class Fixture {
        private final BonRetourRepository bonRetourRepository = mock(BonRetourRepository.class);
        private final BonLivraisonRepository bonLivraisonRepository = mock(BonLivraisonRepository.class);
        private final BonCommandeRepository bonCommandeRepository = mock(BonCommandeRepository.class);
        private final BonReceptionRepository bonReceptionRepository = mock(BonReceptionRepository.class);
        private final MouvementRepository mouvementRepository = mock(MouvementRepository.class);
        private final DetailMouvementRepository detailMouvementRepository = mock(DetailMouvementRepository.class);
        private final StockRepository stockRepository = mock(StockRepository.class);
        private final HistoriqueRepository historiqueRepository = mock(HistoriqueRepository.class);
        private final MouvementService mouvementService = mock(MouvementService.class);
        private final NotificationRetourService notificationRetourService = mock(NotificationRetourService.class);
        private final BonCommandeService bonCommandeService = mock(BonCommandeService.class);
        private final Produit produit = produit();
        private final Departement departement = departement();
        private final BonLivraison livraison;
        private final BonReception reception;
        private final Utilisateur utilisateur = new Utilisateur();
        private final BonRetourService service;

        private Fixture() {
            BonCommande commande = new BonCommande();
            commande.setId(8L);
            commande.setDepartement(departement);
            Fournisseur fournisseur = new Fournisseur();
            fournisseur.setId(3);
            fournisseur.setNom("Fournisseur");
            fournisseur.setEmail("fournisseur@example.test");
            commande.setFournisseur(fournisseur);

            DetailBonCommande detailCommande = new DetailBonCommande();
            detailCommande.setId(12L);
            detailCommande.setBonCommande(commande);
            detailCommande.setProduit(produit);
            detailCommande.setQuantiteCommandee(new BigDecimal("5"));
            commande.getDetails().add(detailCommande);

            livraison = new BonLivraison();
            livraison.setId(10L);
            livraison.setReference("BL-2026-0010");
            livraison.setBonCommande(commande);
            livraison.setStatut("VALIDE");
            livraison.setDateLivraison(LocalDate.now().minusDays(2));
            DetailBonLivraison detailLivraison = new DetailBonLivraison();
            detailLivraison.setBonLivraison(livraison);
            detailLivraison.setDetailBonCommande(detailCommande);
            detailLivraison.setProduit(produit);
            detailLivraison.setQuantiteLivree(new BigDecimal("5"));
            livraison.getDetails().add(detailLivraison);

            reception = new BonReception();
            reception.setId(30L);
            reception.setBonLivraison(livraison);
            reception.setDateArrive(LocalDate.now().minusDays(1));
            reception.setStatut("PARTIELLEMENT_CONFORME");
            DetailBonReception detailReception = new DetailBonReception();
            detailReception.setBonReception(reception);
            detailReception.setProduit(produit);
            detailReception.setQuantiteRecu(new BigDecimal("2"));
            detailReception.setMotifDetail("Trois unités endommagées");
            reception.getDetails().add(detailReception);

            service = new BonRetourService(
                    bonRetourRepository,
                    bonLivraisonRepository,
                    bonCommandeRepository,
                    bonReceptionRepository,
                    mouvementRepository,
                    detailMouvementRepository,
                    stockRepository,
                    historiqueRepository,
                    mouvementService,
                    notificationRetourService,
                    bonCommandeService);
            when(bonCommandeRepository.findByIdForUpdate(8L))
                    .thenReturn(Optional.of(commande));
            when(bonLivraisonRepository.findCompletById(10L)).thenReturn(Optional.of(livraison));
            when(bonLivraisonRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(livraison));
            when(bonReceptionRepository.findCompletById(30L)).thenReturn(Optional.of(reception));
            when(bonReceptionRepository.findFirstByBonLivraisonIdAndStatutIn(eq(10L), anyList()))
                    .thenReturn(Optional.of(reception));
            when(bonRetourRepository.findByBonLivraisonIdComplets(10L)).thenReturn(List.of());
            when(bonRetourRepository.save(any(BonRetour.class))).thenAnswer(invocation -> {
                BonRetour retour = invocation.getArgument(0);
                if (retour.getId() == null) {
                    retour.setId(99L);
                }
                return retour;
            });
        }

        private BonRetourForm formulaire(Long bonReceptionId, BigDecimal quantite) {
            BonRetourForm form = new BonRetourForm();
            form.setBonLivraisonId(10L);
            form.setBonReceptionId(bonReceptionId);
            BonRetourForm.Ligne ligne = new BonRetourForm.Ligne();
            ligne.setProduitId(21);
            ligne.setQuantiteRetournee(quantite);
            ligne.setMotifDetail("Emballage endommagé");
            form.setLignes(List.of(ligne));
            return form;
        }

        private BonRetour retour(Long id, BonReception source, BigDecimal quantite) {
            BonRetour retour = new BonRetour();
            retour.setId(id);
            retour.setBonLivraison(livraison);
            retour.setBonReception(source);
            retour.setStatut("BROUILLON");
            DetailBonRetour detail = new DetailBonRetour();
            detail.setBonRetour(retour);
            detail.setProduit(produit);
            detail.setQuantiteRetournee(quantite);
            retour.getDetails().add(detail);
            return retour;
        }

        private void preparerValidation(BonRetour retour) {
            when(bonRetourRepository.findCompletById(retour.getId())).thenReturn(Optional.of(retour));
            when(bonRetourRepository.findByIdForUpdate(retour.getId())).thenReturn(Optional.of(retour));
        }

        private static Produit produit() {
            Produit produit = new Produit();
            produit.setId(21);
            produit.setLibelle("Clavier");
            return produit;
        }

        private static Departement departement() {
            Departement departement = new Departement();
            departement.setId(4);
            return departement;
        }
    }
}
