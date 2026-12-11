package entreprise.si.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import entreprise.si.dto.BonLivraisonForm;
import entreprise.si.model.BonCommande;
import entreprise.si.model.BonLivraison;
import entreprise.si.model.BonReception;
import entreprise.si.model.BonRetour;
import entreprise.si.model.Departement;
import entreprise.si.model.DetailBonCommande;
import entreprise.si.model.DetailBonLivraison;
import entreprise.si.model.DetailBonReception;
import entreprise.si.model.DetailBonRetour;
import entreprise.si.model.Fournisseur;
import entreprise.si.model.Produit;
import entreprise.si.model.Utilisateur;
import entreprise.si.repository.BonCommandeRepository;
import entreprise.si.repository.BonLivraisonRepository;
import entreprise.si.repository.BonReceptionRepository;
import entreprise.si.repository.BonRetourRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class BonLivraisonServiceTest {

    @Test
    void proposeUneNouvelleLivraisonPourLesQuantitesManquantesEtRetournees() {
        Fixture fixture = new Fixture();
        BonCommande commande = commande("PARTIELLEMENT_LIVRE", 5);
        BonLivraison precedente = livraison(19L, commande, "VALIDE", "5");
        BonReception reception = new BonReception();
        reception.setId(30L);
        reception.setStatut("PARTIELLEMENT_CONFORME");
        DetailBonReception detailReception = new DetailBonReception();
        detailReception.setProduit(precedente.getDetails().getFirst().getProduit());
        detailReception.setQuantiteRecu(new BigDecimal("3"));
        reception.getDetails().add(detailReception);
        BonRetour retour = new BonRetour();
        retour.setStatut("VALIDE");
        DetailBonRetour detailRetour = new DetailBonRetour();
        detailRetour.setProduit(precedente.getDetails().getFirst().getProduit());
        detailRetour.setQuantiteRetournee(BigDecimal.ONE);
        retour.getDetails().add(detailRetour);

        when(fixture.bonCommandeRepository.findCompletById(commande.getId()))
                .thenReturn(Optional.of(commande));
        when(fixture.bonLivraisonRepository.findByBonCommandeIdComplets(commande.getId()))
                .thenReturn(List.of(precedente));
        when(fixture.bonReceptionRepository.findByBonLivraisonIdAndStatutIn(
                precedente.getId(), List.of("CONFORME", "PARTIELLEMENT_CONFORME", "NON_CONFORME")))
                .thenReturn(List.of(reception));
        when(fixture.bonRetourRepository.findByBonLivraisonIdComplets(precedente.getId()))
                .thenReturn(List.of(retour));

        BonLivraisonForm form = new BonLivraisonForm();
        form.setBonCommandeId(commande.getId());
        BonLivraisonService.BonLivraisonFormulaire formulaire =
                fixture.service.preparerFormulaire(form);

        assertEquals(new BigDecimal("2"), formulaire.form().getLignes().getFirst().getQuantiteDejaLivree());
        assertEquals(new BigDecimal("3"), formulaire.form().getLignes().getFirst().getQuantiteDisponible());
    }

    @Test
    void genereUneReferenceUniqueEtEnregistreLesQuantitesEnBrouillon() {
        Fixture fixture = new Fixture();
        BonCommande commande = commande("ENVOYE", 5);
        when(fixture.bonCommandeRepository.findByIdForUpdate(commande.getId()))
                .thenReturn(Optional.of(commande));
        when(fixture.bonCommandeRepository.findCompletById(commande.getId()))
                .thenReturn(Optional.of(commande));
        when(fixture.bonLivraisonRepository.findByBonCommandeIdComplets(commande.getId()))
                .thenReturn(List.of());
        when(fixture.bonLivraisonRepository.saveAndFlush(any(BonLivraison.class)))
                .thenAnswer(invocation -> {
                    BonLivraison livraison = invocation.getArgument(0);
                    livraison.setId(12L);
                    return livraison;
                });

        BonLivraisonForm form = new BonLivraisonForm();
        form.setBonCommandeId(commande.getId());
        form.setDateLivraison(LocalDate.of(2026, 12, 11));
        form.setLignes(List.of(ligne(100L, "3")));

        BonLivraison livraison = fixture.service.enregistrer(form, new Utilisateur());

        assertEquals("BL-2026-0012", livraison.getReference());
        assertEquals("BROUILLON", livraison.getStatut());
        assertEquals(1, livraison.getDetails().size());
        assertEquals(new BigDecimal("3"), livraison.getDetails().getFirst().getQuantiteLivree());
    }

    @Test
    void refuseUnCumulQuiDepasseLaQuantiteCommandee() {
        Fixture fixture = new Fixture();
        BonCommande commande = commande("ENVOYE", 5);
        BonLivraison actuelle = livraison(20L, commande, "BROUILLON", "3");
        BonLivraison precedente = livraison(19L, commande, "VALIDE", "3");
        when(fixture.bonLivraisonRepository.findCompletById(20L)).thenReturn(Optional.of(actuelle));
        when(fixture.bonCommandeRepository.findByIdForUpdate(commande.getId())).thenReturn(Optional.of(commande));
        when(fixture.bonLivraisonRepository.findByIdForUpdate(20L)).thenReturn(Optional.of(actuelle));
        when(fixture.bonCommandeRepository.findCompletById(commande.getId())).thenReturn(Optional.of(commande));
        when(fixture.bonLivraisonRepository.findByBonCommandeIdComplets(commande.getId()))
                .thenReturn(List.of(precedente, actuelle));

        assertThrows(IllegalStateException.class, () -> fixture.service.valider(20L));
        verify(fixture.bonCommandeService, never()).marquerPartiellementLivre(commande.getId());
    }

    @Test
    void passeLaCommandeEnPartiellementLivreApresUneLivraisonPartielle() {
        Fixture fixture = new Fixture();
        BonCommande commande = commande("ENVOYE", 5);
        BonLivraison livraison = livraison(20L, commande, "BROUILLON", "2");
        preparerValidation(fixture, commande, livraison);

        BonLivraison validee = fixture.service.valider(20L);

        assertEquals("VALIDE", validee.getStatut());
        verify(fixture.bonCommandeService).marquerPartiellementLivre(commande.getId());
    }

    @Test
    void gardeLaCommandeOuverteJusquaLaReceptionMemeQuandToutEstExpedie() {
        Fixture fixture = new Fixture();
        BonCommande commande = commande("ENVOYE", 2);
        BonLivraison livraison = livraison(20L, commande, "BROUILLON", "2");
        preparerValidation(fixture, commande, livraison);

        fixture.service.valider(20L);

        verify(fixture.bonCommandeService).marquerPartiellementLivre(commande.getId());
    }

    private void preparerValidation(Fixture fixture, BonCommande commande, BonLivraison livraison) {
        when(fixture.bonLivraisonRepository.findCompletById(livraison.getId()))
                .thenReturn(Optional.of(livraison));
        when(fixture.bonCommandeRepository.findByIdForUpdate(commande.getId()))
                .thenReturn(Optional.of(commande));
        when(fixture.bonLivraisonRepository.findByIdForUpdate(livraison.getId()))
                .thenReturn(Optional.of(livraison));
        when(fixture.bonCommandeRepository.findCompletById(commande.getId()))
                .thenReturn(Optional.of(commande));
        when(fixture.bonLivraisonRepository.findByBonCommandeIdComplets(commande.getId()))
                .thenReturn(List.of(livraison));
        when(fixture.bonLivraisonRepository.saveAndFlush(any(BonLivraison.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    private BonLivraisonForm.Ligne ligne(Long detailId, String quantite) {
        BonLivraisonForm.Ligne ligne = new BonLivraisonForm.Ligne();
        ligne.setDetailBonCommandeId(detailId);
        ligne.setQuantiteLivree(new BigDecimal(quantite));
        return ligne;
    }

    private BonLivraison livraison(Long id, BonCommande commande, String statut, String quantite) {
        BonLivraison livraison = new BonLivraison();
        livraison.setId(id);
        livraison.setBonCommande(commande);
        livraison.setStatut(statut);
        livraison.setDateLivraison(LocalDate.now());
        DetailBonLivraison detail = new DetailBonLivraison();
        detail.setBonLivraison(livraison);
        detail.setDetailBonCommande(commande.getDetails().getFirst());
        detail.setProduit(commande.getDetails().getFirst().getProduit());
        detail.setQuantiteLivree(new BigDecimal(quantite));
        livraison.getDetails().add(detail);
        return livraison;
    }

    private BonCommande commande(String statut, int quantiteCommandee) {
        BonCommande commande = new BonCommande();
        commande.setId(88L);
        commande.setStatut(statut);
        commande.setDateCommande(LocalDate.now());
        commande.setFournisseur(new Fournisseur());
        Departement departement = new Departement();
        departement.setId(4);
        commande.setDepartement(departement);
        Produit produit = new Produit();
        produit.setId(30);
        produit.setLibelle("Papier");
        DetailBonCommande detail = new DetailBonCommande();
        detail.setId(100L);
        detail.setBonCommande(commande);
        detail.setProduit(produit);
        detail.setQuantiteCommandee(BigDecimal.valueOf(quantiteCommandee));
        commande.getDetails().add(detail);
        return commande;
    }

    private static class Fixture {
        private final BonLivraisonRepository bonLivraisonRepository = mock(BonLivraisonRepository.class);
        private final BonCommandeRepository bonCommandeRepository = mock(BonCommandeRepository.class);
        private final BonReceptionRepository bonReceptionRepository = mock(BonReceptionRepository.class);
        private final BonRetourRepository bonRetourRepository = mock(BonRetourRepository.class);
        private final BonCommandeService bonCommandeService = mock(BonCommandeService.class);
        private final BonLivraisonService service = new BonLivraisonService(
                bonLivraisonRepository,
                bonCommandeRepository,
                bonReceptionRepository,
                bonRetourRepository,
                bonCommandeService);
    }
}
