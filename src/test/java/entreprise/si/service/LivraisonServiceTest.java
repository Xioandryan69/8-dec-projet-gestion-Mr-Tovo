package entreprise.si.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import entreprise.si.model.DemandeAchat;
import entreprise.si.model.Departement;
import entreprise.si.model.LigneDemande;
import entreprise.si.model.Mouvement;
import entreprise.si.model.Produit;
import entreprise.si.model.Stock;
import entreprise.si.repository.DetailMouvementRepository;
import entreprise.si.repository.DemandeAchatRepository;
import entreprise.si.repository.HistoriqueRepository;
import entreprise.si.repository.MouvementRepository;
import entreprise.si.repository.StockRepository;
import entreprise.si.repository.UtilisateurRepository;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LivraisonServiceTest {

    private DemandeAchatRepository demandeAchatRepository;
    private MouvementRepository mouvementRepository;
    private DetailMouvementRepository detailMouvementRepository;
    private StockRepository stockRepository;
    private HistoriqueRepository historiqueRepository;
    private UtilisateurRepository utilisateurRepository;
    private LivraisonService livraisonService;

    @BeforeEach
    void setUp() {
        demandeAchatRepository = mock(DemandeAchatRepository.class);
        mouvementRepository = mock(MouvementRepository.class);
        detailMouvementRepository = mock(DetailMouvementRepository.class);
        stockRepository = mock(StockRepository.class);
        historiqueRepository = mock(HistoriqueRepository.class);
        utilisateurRepository = mock(UtilisateurRepository.class);
        livraisonService = new LivraisonService(
                demandeAchatRepository,
                mouvementRepository,
                detailMouvementRepository,
                stockRepository,
                historiqueRepository,
                utilisateurRepository);
    }

    @Test
    void enregistreUneLivraisonCompleteEtActualiseLeStock() {
        Departement departement = new Departement();
        departement.setId(7);

        Produit produit = new Produit();
        produit.setId(11);

        LigneDemande ligne = new LigneDemande();
        ligne.setProduit(produit);
        ligne.setQuantite(5);

        DemandeAchat demande = new DemandeAchat();
        demande.setId(20);
        demande.setDepartement(departement);
        demande.setStatut("VALIDEE_GESTIONNAIRE");
        demande.ajouterLigne(ligne);

        Stock stock = new Stock();
        stock.setProduit(produit);
        stock.setDepartement(departement);
        stock.setQuantite(10);
        stock.setStockMinimum(2);

        when(demandeAchatRepository.findAvecLignesById(20)).thenReturn(Optional.of(demande));
        when(mouvementRepository.save(any(Mouvement.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(historiqueRepository.sumQuantitesLivrees(11,
                "Livraison de la demande d'achat #20 : produit #11")).thenReturn(0L);
        when(stockRepository.findByProduitIdAndDepartementId(11, 7)).thenReturn(Optional.of(stock));

        Mouvement mouvement = livraisonService.enregistrerLivraison(20, Map.of(11, 5), null);

        assertEquals("ENTREE", mouvement.getType());
        assertEquals("CLOTUREE", demande.getStatut());
        assertEquals(15, stock.getQuantite());
        verify(detailMouvementRepository).save(any());
        verify(historiqueRepository).save(any());
    }

    @Test
    void refuseUneLivraisonSuperieureAlaQuantiteDemandee() {
        Departement departement = new Departement();
        departement.setId(7);

        Produit produit = new Produit();
        produit.setId(11);

        LigneDemande ligne = new LigneDemande();
        ligne.setProduit(produit);
        ligne.setQuantite(5);

        DemandeAchat demande = new DemandeAchat();
        demande.setId(20);
        demande.setDepartement(departement);
        demande.setStatut("ENVOYEE");
        demande.ajouterLigne(ligne);

        when(demandeAchatRepository.findAvecLignesById(20)).thenReturn(Optional.of(demande));
        when(mouvementRepository.save(any(Mouvement.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertThrows(IllegalArgumentException.class,
                () -> livraisonService.enregistrerLivraison(20, Map.of(11, 6), null));
    }
}
