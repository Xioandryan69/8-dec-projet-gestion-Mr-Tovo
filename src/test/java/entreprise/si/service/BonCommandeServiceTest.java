package entreprise.si.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import entreprise.si.dto.BonCommandeForm;
import entreprise.si.model.BonCommande;
import entreprise.si.model.BonLivraison;
import entreprise.si.model.BonReception;
import entreprise.si.model.BonRetour;
import entreprise.si.model.Critere;
import entreprise.si.model.DemandeAchat;
import entreprise.si.model.Departement;
import entreprise.si.model.DetailBonCommande;
import entreprise.si.model.DetailBonLivraison;
import entreprise.si.model.DetailBonReception;
import entreprise.si.model.DetailBonRetour;
import entreprise.si.model.DetailFournisseurReponse;
import entreprise.si.model.Fournisseur;
import entreprise.si.model.FournisseurDemande;
import entreprise.si.model.FournisseurReponse;
import entreprise.si.model.FournisseurReponseCritere;
import entreprise.si.model.Historique;
import entreprise.si.model.LigneDemande;
import entreprise.si.model.Produit;
import entreprise.si.model.Utilisateur;
import entreprise.si.repository.BonCommandeRepository;
import entreprise.si.repository.BonLivraisonRepository;
import entreprise.si.repository.BonReceptionRepository;
import entreprise.si.repository.BonRetourRepository;
import entreprise.si.repository.DemandeAchatRepository;
import entreprise.si.repository.FournisseurReponseCritereRepository;
import entreprise.si.repository.FournisseurReponseRepository;
import entreprise.si.repository.FournisseurRepository;
import entreprise.si.repository.HistoriqueRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class BonCommandeServiceTest {

    @Test
    void clotureApresReceptionCompletePuisReouvreApresRetourValide() {
        Fixture fixture = new Fixture();
        Produit produit = produit(30, "Papier");
        BonCommande commande = new BonCommande();
        commande.setId(50L);
        commande.setStatut("PARTIELLEMENT_LIVRE");
        DetailBonCommande detailCommande = new DetailBonCommande();
        detailCommande.setId(100L);
        detailCommande.setBonCommande(commande);
        detailCommande.setProduit(produit);
        detailCommande.setQuantiteCommandee(new BigDecimal("5"));
        commande.getDetails().add(detailCommande);

        BonLivraison livraison = new BonLivraison();
        livraison.setId(12L);
        livraison.setStatut("VALIDE");
        DetailBonLivraison detailLivraison = new DetailBonLivraison();
        detailLivraison.setDetailBonCommande(detailCommande);
        detailLivraison.setProduit(produit);
        detailLivraison.setQuantiteLivree(new BigDecimal("5"));
        livraison.getDetails().add(detailLivraison);

        BonReception reception = new BonReception();
        reception.setStatut("CONFORME");
        DetailBonReception detailReception = new DetailBonReception();
        detailReception.setProduit(produit);
        detailReception.setQuantiteRecu(new BigDecimal("4"));
        reception.getDetails().add(detailReception);

        BonRetour retour = new BonRetour();
        retour.setStatut("VALIDE");
        DetailBonRetour detailRetour = new DetailBonRetour();
        detailRetour.setProduit(produit);
        detailRetour.setQuantiteRetournee(new BigDecimal("2"));
        retour.getDetails().add(detailRetour);

        when(fixture.bonCommandeRepository.findByIdForUpdate(50L)).thenReturn(Optional.of(commande));
        when(fixture.bonCommandeRepository.findCompletById(50L)).thenReturn(Optional.of(commande));
        when(fixture.bonCommandeRepository.save(any(BonCommande.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(fixture.bonLivraisonRepository.findByBonCommandeIdComplets(50L)).thenReturn(List.of(livraison));
        when(fixture.bonReceptionRepository.findByBonLivraisonIdAndStatutIn(
                12L, List.of("CONFORME", "PARTIELLEMENT_CONFORME")))
                .thenReturn(List.of(reception));
        when(fixture.bonRetourRepository.findByBonLivraisonIdComplets(12L)).thenReturn(List.of());

        BonCommande partiellementRecue = fixture.service.actualiserStatutApresReceptionOuRetour(50L);
        assertEquals("PARTIELLEMENT_LIVRE", partiellementRecue.getStatut());

        detailReception.setQuantiteRecu(new BigDecimal("5"));
        BonCommande recue = fixture.service.actualiserStatutApresReceptionOuRetour(50L);
        assertEquals("LIVRE", recue.getStatut());

        when(fixture.bonRetourRepository.findByBonLivraisonIdComplets(12L)).thenReturn(List.of(retour));
        BonCommande reouverte = fixture.service.actualiserStatutApresReceptionOuRetour(50L);
        assertEquals("PARTIELLEMENT_LIVRE", reouverte.getStatut());
    }

    @Test
    void creeLeBonDepuisLaReponseRetenueAvecLePrixDuCritere() {
        Fixture fixture = new Fixture();
        Produit produit = produit(30, "Papier");
        DemandeAchat demande = demande(4, produit, 3);
        Fournisseur fournisseur = fournisseur(7);
        FournisseurReponse reponse = reponse(12L, "RETENUE", demande, fournisseur, produit, 3);
        FournisseurReponseCritere criterePrix = new FournisseurReponseCritere();
        Critere critere = new Critere();
        critere.setLibelle("Prix unitaire");
        criterePrix.setCritere(critere);
        criterePrix.setDetailFournisseurReponse(reponse.getLignes().getFirst());
        criterePrix.setValeur("12,50 MGA");

        when(fixture.reponseRepository.findCompletById(12L)).thenReturn(Optional.of(reponse));
        when(fixture.bonCommandeRepository.findByFournisseurReponseId(12L)).thenReturn(Optional.empty());
        when(fixture.critereRepository.findByDetailReponseIds(List.of(22L)))
                .thenReturn(List.of(criterePrix));
        when(fixture.bonCommandeRepository.save(any(BonCommande.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        BonCommande commande = fixture.service.creerDepuisReponse(12, utilisateur(9));

        assertEquals(1, commande.getDetails().size());
        assertEquals(new BigDecimal("3"), commande.getDetails().getFirst().getQuantiteCommandee());
        assertEquals(new BigDecimal("12.50"), commande.getDetails().getFirst().getPrixUnitaire());
        assertEquals(new BigDecimal("37.50"), commande.getMontantTotal());
        assertEquals(reponse, commande.getFournisseurReponse());
    }

    @Test
    void refuseDeCreerUnBonDepuisUneReponseNonRetenue() {
        Fixture fixture = new Fixture();
        FournisseurReponse reponse = reponse(
                12L, "RECUE", demande(4, produit(30, "Papier"), 3), fournisseur(7), produit(30, "Papier"), 3);
        when(fixture.reponseRepository.findCompletById(12L)).thenReturn(Optional.of(reponse));
        when(fixture.bonCommandeRepository.findByFournisseurReponseId(12L)).thenReturn(Optional.empty());

        assertThrows(IllegalStateException.class,
                () -> fixture.service.creerDepuisReponse(12, utilisateur(9)));
        verify(fixture.bonCommandeRepository, never()).save(any(BonCommande.class));
    }

    @Test
    void calculeLeTotalDuBonManuelEtTraceSaValidation() {
        Fixture fixture = new Fixture();
        Produit produit = produit(30, "Papier");
        DemandeAchat demande = demande(4, produit, 5);
        demande.setStatut("VALIDEE");
        Fournisseur fournisseur = fournisseur(7);
        when(fixture.demandeRepository.findAvecLignesById(4)).thenReturn(Optional.of(demande));
        when(fixture.fournisseurRepository.findById(7)).thenReturn(Optional.of(fournisseur));
        when(fixture.bonCommandeRepository.save(any(BonCommande.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        BonCommandeForm form = new BonCommandeForm();
        form.setDemandeId(4);
        form.setFournisseurId(7);
        BonCommandeForm.Ligne ligneForm = new BonCommandeForm.Ligne();
        ligneForm.setProduitId(30);
        ligneForm.setSelectionnee(true);
        ligneForm.setQuantite(new BigDecimal("2"));
        ligneForm.setPrixUnitaire(new BigDecimal("5.25"));
        form.setLignes(List.of(ligneForm));

        BonCommande commande = fixture.service.creerManuel(form, utilisateur(9));
        commande.setId(50L);
        when(fixture.bonCommandeRepository.findByIdForUpdate(50L)).thenReturn(Optional.of(commande));
        when(fixture.bonCommandeRepository.findCompletById(50L)).thenReturn(Optional.of(commande));
        when(fixture.bonCommandeRepository.save(any(BonCommande.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        BonCommande validee = fixture.service.valider(50L, utilisateur(9));

        assertEquals(new BigDecimal("10.50"), commande.getMontantTotal());
        assertEquals("VALIDE", validee.getStatut());
        ArgumentCaptor<Historique> historique = ArgumentCaptor.forClass(Historique.class);
        verify(fixture.historiqueRepository).save(historique.capture());
        assertEquals("BON_COMMANDE_VALIDE", historique.getValue().getTypeMouvement());
        assertEquals(0, historique.getValue().getQuantite());
        assertEquals("Bon de commande #50 — quantité commandée : 2.00, montant : 10.5000",
                historique.getValue().getMotif());
    }

    @Test
    void envoieLeBonAuFournisseurPuisPasseAuStatutEnvoye() {
        Fixture fixture = new Fixture();
        BonCommande commande = commandeValidee();
        when(fixture.bonCommandeRepository.findByIdForUpdate(50L)).thenReturn(Optional.of(commande));
        when(fixture.bonCommandeRepository.findCompletById(50L)).thenReturn(Optional.of(commande));
        when(fixture.emailService.envoyerBonCommandeFournisseur(
                any(), any(), any(), any(), any(), any()))
                .thenReturn(CompletableFuture.completedFuture(null));
        when(fixture.bonCommandeRepository.save(any(BonCommande.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        BonCommande resultat = fixture.service.envoyerEmail(50L);

        assertEquals("ENVOYE", resultat.getStatut());
    }

    @Test
    void conserveLeStatutValideSiLeCourrielEchoue() {
        Fixture fixture = new Fixture();
        BonCommande commande = commandeValidee();
        when(fixture.bonCommandeRepository.findByIdForUpdate(50L)).thenReturn(Optional.of(commande));
        when(fixture.bonCommandeRepository.findCompletById(50L)).thenReturn(Optional.of(commande));
        when(fixture.emailService.envoyerBonCommandeFournisseur(
                any(), any(), any(), any(), any(), any()))
                .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("SMTP indisponible")));

        assertThrows(IllegalStateException.class, () -> fixture.service.envoyerEmail(50L));
        assertEquals("VALIDE", commande.getStatut());
        verify(fixture.bonCommandeRepository, never()).save(any(BonCommande.class));
    }

    private FournisseurReponse reponse(
            Long id,
            String statut,
            DemandeAchat demande,
            Fournisseur fournisseur,
            Produit produit,
            int quantite) {
        FournisseurDemande fournisseurDemande = new FournisseurDemande();
        fournisseurDemande.setFournisseur(fournisseur);
        fournisseurDemande.setDemandeAchat(demande);
        FournisseurReponse reponse = new FournisseurReponse();
        reponse.setId(id);
        reponse.setStatut(statut);
        reponse.setFournisseurDemande(fournisseurDemande);
        DetailFournisseurReponse offre = new DetailFournisseurReponse();
        offre.setId(22L);
        offre.setFournisseurReponse(reponse);
        offre.setLigneDemande(demande.getLignes().getFirst());
        offre.setStatut("RETENU");
        offre.setQuantiteProposee(BigDecimal.valueOf(quantite));
        offre.setPrixUnitaire(new BigDecimal("15.00"));
        reponse.getLignes().add(offre);
        return reponse;
    }

    private DemandeAchat demande(Integer id, Produit produit, int quantite) {
        DemandeAchat demande = new DemandeAchat();
        demande.setId(id);
        demande.setStatut("VALIDEE");
        Departement departement = new Departement();
        departement.setId(2);
        demande.setDepartement(departement);
        LigneDemande ligne = new LigneDemande();
        ligne.setId(3);
        ligne.setDemandeAchat(demande);
        ligne.setProduit(produit);
        ligne.setQuantite(quantite);
        demande.getLignes().add(ligne);
        return demande;
    }

    private Produit produit(Integer id, String libelle) {
        Produit produit = new Produit();
        produit.setId(id);
        produit.setLibelle(libelle);
        return produit;
    }

    private Fournisseur fournisseur(Integer id) {
        Fournisseur fournisseur = new Fournisseur();
        fournisseur.setId(id);
        fournisseur.setNom("Fournisseur test");
        fournisseur.setEmail("supplier@example.test");
        return fournisseur;
    }

    private Utilisateur utilisateur(Integer id) {
        Utilisateur utilisateur = new Utilisateur();
        utilisateur.setId(id);
        return utilisateur;
    }

    private BonCommande commandeValidee() {
        Produit produit = produit(30, "Papier");
        BonCommande commande = new BonCommande();
        commande.setId(50L);
        commande.setStatut("VALIDE");
        commande.setDemandeAchat(demande(4, produit, 3));
        commande.setFournisseur(fournisseur(7));
        commande.setDateCommande(LocalDate.now());
        commande.setMontantTotal(new BigDecimal("37.50"));
        DetailBonCommande detail = new DetailBonCommande();
        detail.setBonCommande(commande);
        detail.setProduit(produit);
        detail.setQuantiteCommandee(new BigDecimal("3.00"));
        detail.setPrixUnitaire(new BigDecimal("12.50"));
        commande.getDetails().add(detail);
        return commande;
    }

    private static class Fixture {
        private final BonCommandeRepository bonCommandeRepository = mock(BonCommandeRepository.class);
        private final BonLivraisonRepository bonLivraisonRepository = mock(BonLivraisonRepository.class);
        private final BonReceptionRepository bonReceptionRepository = mock(BonReceptionRepository.class);
        private final BonRetourRepository bonRetourRepository = mock(BonRetourRepository.class);
        private final DemandeAchatRepository demandeRepository = mock(DemandeAchatRepository.class);
        private final FournisseurRepository fournisseurRepository = mock(FournisseurRepository.class);
        private final FournisseurReponseRepository reponseRepository = mock(FournisseurReponseRepository.class);
        private final FournisseurReponseCritereRepository critereRepository =
                mock(FournisseurReponseCritereRepository.class);
        private final HistoriqueRepository historiqueRepository = mock(HistoriqueRepository.class);
        private final EmailService emailService = mock(EmailService.class);
        private final BonCommandeService service = new BonCommandeService(
                bonCommandeRepository,
                bonLivraisonRepository,
                bonReceptionRepository,
                bonRetourRepository,
                demandeRepository,
                fournisseurRepository,
                reponseRepository,
                critereRepository,
                historiqueRepository,
                emailService);
    }
}
