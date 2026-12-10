package entreprise.si.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import entreprise.si.model.DetailMouvement;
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
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SatisfactionStockServiceTest {

    private DemandeAchatRepository demandeAchatRepository;
    private StockRepository stockRepository;
    private MouvementRepository mouvementRepository;
    private DetailMouvementRepository detailMouvementRepository;
    private HistoriqueRepository historiqueRepository;
    private UtilisateurRepository utilisateurRepository;
    private SatisfactionStockService service;

    @BeforeEach
    void setUp() {
        demandeAchatRepository = mock(DemandeAchatRepository.class);
        stockRepository = mock(StockRepository.class);
        mouvementRepository = mock(MouvementRepository.class);
        detailMouvementRepository = mock(DetailMouvementRepository.class);
        historiqueRepository = mock(HistoriqueRepository.class);
        utilisateurRepository = mock(UtilisateurRepository.class);
        service = new SatisfactionStockService(
                demandeAchatRepository,
                stockRepository,
                mouvementRepository,
                detailMouvementRepository,
                historiqueRepository,
                utilisateurRepository);
    }

    @Test
    void satisfaitUneDemandeQuandLeStockEstDisponible() {
        Departement departement = new Departement();
        departement.setId(7);
        Produit produit = new Produit();
        produit.setId(11);

        LigneDemande ligne = new LigneDemande();
        ligne.setProduit(produit);
        ligne.setQuantite(3);

        DemandeAchat demande = new DemandeAchat();
        demande.setId(20);
        demande.setDepartement(departement);
        demande.setStatut("ENVOYEE");
        demande.ajouterLigne(ligne);

        Stock stock = new Stock();
        stock.setProduit(produit);
        stock.setDepartement(departement);
        stock.setQuantite(10);

        when(demandeAchatRepository.findAvecLignesById(20)).thenReturn(Optional.of(demande));
        when(stockRepository.findByProduitIdAndDepartementId(11, 7)).thenReturn(Optional.of(stock));
        when(mouvementRepository.save(any(Mouvement.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Mouvement mouvement = service.satisfaireDepuisStock(20, null);

        assertEquals("SORTIE", mouvement.getType());
        assertEquals(7, stock.getQuantite());
        assertEquals("CLOTUREE", demande.getStatut());
        verify(detailMouvementRepository).save(any(DetailMouvement.class));
        verify(historiqueRepository).save(any());
    }

    @Test
    void basculeVersLachatQuandLeStockEstInsuffisant() {
        Departement departement = new Departement();
        departement.setId(7);
        Produit produit = new Produit();
        produit.setId(11);

        LigneDemande ligne = new LigneDemande();
        ligne.setProduit(produit);
        ligne.setQuantite(15);

        DemandeAchat demande = new DemandeAchat();
        demande.setId(21);
        demande.setDepartement(departement);
        demande.setStatut("ENVOYEE");
        demande.ajouterLigne(ligne);

        Stock stock = new Stock();
        stock.setProduit(produit);
        stock.setDepartement(departement);
        stock.setQuantite(4);

        when(demandeAchatRepository.findAvecLignesById(21)).thenReturn(Optional.of(demande));
        when(stockRepository.findByProduitIdAndDepartementId(11, 7)).thenReturn(Optional.of(stock));

        Mouvement mouvement = service.satisfaireDepuisStock(21, null);

        assertNull(mouvement);
        assertEquals("VALIDEE_GESTIONNAIRE", demande.getStatut());
        assertEquals(4, stock.getQuantite());
        verify(mouvementRepository, never()).save(any());
    }
}
