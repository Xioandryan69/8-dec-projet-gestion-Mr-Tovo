package entreprise.si.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import entreprise.si.model.Departement;
import entreprise.si.model.DetailInventaire;
import entreprise.si.model.DetailMouvement;
import entreprise.si.model.Historique;
import entreprise.si.model.Inventaire;
import entreprise.si.model.Mouvement;
import entreprise.si.model.Produit;
import entreprise.si.model.Stock;
import entreprise.si.repository.DetailInventaireRepository;
import entreprise.si.repository.DetailMouvementRepository;
import entreprise.si.repository.HistoriqueRepository;
import entreprise.si.repository.InventaireRepository;
import entreprise.si.repository.MouvementRepository;
import entreprise.si.repository.StockRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class InventaireServiceTest {

    private InventaireRepository inventaireRepository;
    private DetailInventaireRepository detailInventaireRepository;
    private StockRepository stockRepository;
    private MouvementRepository mouvementRepository;
    private DetailMouvementRepository detailMouvementRepository;
    private HistoriqueRepository historiqueRepository;
    private InventaireService service;

    @BeforeEach
    void setUp() {
        inventaireRepository = mock(InventaireRepository.class);
        detailInventaireRepository = mock(DetailInventaireRepository.class);
        stockRepository = mock(StockRepository.class);
        mouvementRepository = mock(MouvementRepository.class);
        detailMouvementRepository = mock(DetailMouvementRepository.class);
        historiqueRepository = mock(HistoriqueRepository.class);
        service = new InventaireService(
                inventaireRepository,
                detailInventaireRepository,
                stockRepository,
                mouvementRepository,
                detailMouvementRepository,
                historiqueRepository);
    }

    @Test
    void valideEtCreerDeuxMouvementsPourLesEcartsPositifEtNegatif() {
        Departement departement = new Departement();
        departement.setId(7);

        Inventaire inventaire = new Inventaire();
        inventaire.setId(20);
        inventaire.setReference("INV-2026-001");
        inventaire.setDepartement(departement);
        inventaire.setStatut("EN_COURS");

        Produit surplus = new Produit();
        surplus.setId(11);
        Produit manque = new Produit();
        manque.setId(12);

        DetailInventaire detailSurplus = new DetailInventaire();
        detailSurplus.setProduit(surplus);
        detailSurplus.setQuantiteTheorique(10);
        detailSurplus.setQuantitePhysique(12);

        DetailInventaire detailManque = new DetailInventaire();
        detailManque.setProduit(manque);
        detailManque.setQuantiteTheorique(5);
        detailManque.setQuantitePhysique(3);

        Stock stockSurplus = new Stock();
        stockSurplus.setProduit(surplus);
        stockSurplus.setDepartement(departement);
        stockSurplus.setQuantite(10);

        Stock stockManque = new Stock();
        stockManque.setProduit(manque);
        stockManque.setDepartement(departement);
        stockManque.setQuantite(5);

        when(inventaireRepository.findAvecRelationsByIdForUpdate(20)).thenReturn(Optional.of(inventaire));
        when(detailInventaireRepository.findByInventaireIdAvecProduits(20))
                .thenReturn(List.of(detailSurplus, detailManque));
        when(stockRepository.findByProduitIdAndDepartementIdForUpdate(11, 7))
                .thenReturn(Optional.of(stockSurplus));
        when(stockRepository.findByProduitIdAndDepartementIdForUpdate(12, 7))
                .thenReturn(Optional.of(stockManque));
        when(mouvementRepository.save(any(Mouvement.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(inventaireRepository.save(any(Inventaire.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Inventaire resultat = service.validerEtAjuster(20);

        assertEquals("VALIDE", resultat.getStatut());
        assertEquals(12, stockSurplus.getQuantite());
        assertEquals(3, stockManque.getQuantite());
        verify(mouvementRepository, org.mockito.Mockito.times(2)).save(any(Mouvement.class));
        verify(detailMouvementRepository, org.mockito.Mockito.times(2)).save(any(DetailMouvement.class));
        verify(historiqueRepository, org.mockito.Mockito.times(2)).save(any(Historique.class));
    }

    @Test
    void neCreeAucunMouvementQuandIlNyAPasDecart() {
        Departement departement = new Departement();
        departement.setId(7);

        Inventaire inventaire = new Inventaire();
        inventaire.setId(21);
        inventaire.setReference("INV-2026-002");
        inventaire.setDepartement(departement);
        inventaire.setStatut("EN_COURS");

        Produit produit = new Produit();
        produit.setId(11);

        DetailInventaire detail = new DetailInventaire();
        detail.setProduit(produit);
        detail.setQuantiteTheorique(5);
        detail.setQuantitePhysique(5);

        Stock stock = new Stock();
        stock.setProduit(produit);
        stock.setDepartement(departement);
        stock.setQuantite(5);

        when(inventaireRepository.findAvecRelationsByIdForUpdate(21)).thenReturn(Optional.of(inventaire));
        when(detailInventaireRepository.findByInventaireIdAvecProduits(21)).thenReturn(List.of(detail));
        when(stockRepository.findByProduitIdAndDepartementIdForUpdate(11, 7)).thenReturn(Optional.of(stock));
        when(inventaireRepository.save(any(Inventaire.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Inventaire resultat = service.validerEtAjuster(21);

        assertEquals("VALIDE", resultat.getStatut());
        assertEquals(5, stock.getQuantite());
        verify(mouvementRepository, never()).save(any(Mouvement.class));
    }

    @Test
    void refuseDeValiderDeuxFois() {
        Departement departement = new Departement();
        departement.setId(7);

        Inventaire inventaire = new Inventaire();
        inventaire.setId(22);
        inventaire.setDepartement(departement);
        inventaire.setStatut("VALIDE");

        when(inventaireRepository.findAvecRelationsByIdForUpdate(22)).thenReturn(Optional.of(inventaire));

        assertThrows(IllegalStateException.class, () -> service.validerEtAjuster(22));
    }
}
