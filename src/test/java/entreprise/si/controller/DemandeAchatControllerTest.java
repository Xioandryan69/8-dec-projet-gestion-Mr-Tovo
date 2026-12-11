package entreprise.si.controller;

import entreprise.si.model.Departement;
import entreprise.si.model.Produit;
import entreprise.si.model.Stock;
import entreprise.si.repository.StockRepository;
import entreprise.si.service.DemandeAchatCritereService;
import entreprise.si.service.DemandeAchatService;
import entreprise.si.service.DepartementService;
import entreprise.si.service.FournisseurReponseExcelService;
import entreprise.si.service.LivraisonService;
import entreprise.si.service.ProduitService;
import entreprise.si.service.SatisfactionStockService;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class DemandeAchatControllerTest {

    @Test
    void prefillStockOpensFormWithoutCreatingPurchaseRequest() {
        DemandeAchatService demandeAchatService = mock(DemandeAchatService.class);
        StockRepository stockRepository = mock(StockRepository.class);
        DepartementService departementService = mock(DepartementService.class);
        ProduitService produitService = mock(ProduitService.class);
        DemandeAchatCritereService critereService = mock(DemandeAchatCritereService.class);
        Departement departement = new Departement();
        Produit produit = new Produit();
        produit.setId(42);
        Stock stock = new Stock();
        stock.setQuantite(3);
        stock.setStockMinimum(10);
        stock.setDepartement(departement);
        stock.setProduit(produit);
        when(stockRepository.findById(7)).thenReturn(Optional.of(stock));
        when(departementService.findAll()).thenReturn(List.of(departement));
        when(produitService.findAll()).thenReturn(List.of(produit));
        when(critereService.findAllCriteres()).thenReturn(List.of());

        DemandeAchatController controller = new DemandeAchatController(
                demandeAchatService,
                departementService,
                produitService,
                stockRepository,
                critereService,
                mock(LivraisonService.class),
                mock(SatisfactionStockService.class),
                mock(FournisseurReponseExcelService.class));
        ExtendedModelMap model = new ExtendedModelMap();

        String view = controller.createForm(7, model);

        assertEquals("demandes-achat/form", view);
        assertSame(departement,
                ((entreprise.si.model.DemandeAchat) model.get("demande")).getDepartement());
        assertEquals(Integer.valueOf(42), model.get("prefillProduitId"));
        assertEquals(Integer.valueOf(7), model.get("prefillQuantite"));
        verifyNoInteractions(demandeAchatService);
    }

    @Test
    void refusesStockPrefillWhenTheStockNoLongerTriggersAnAlert() {
        StockRepository stockRepository = mock(StockRepository.class);
        Stock stock = new Stock();
        stock.setQuantite(11);
        stock.setStockMinimum(10);
        when(stockRepository.findById(7)).thenReturn(Optional.of(stock));
        DemandeAchatController controller = new DemandeAchatController(
                mock(DemandeAchatService.class),
                mock(DepartementService.class),
                mock(ProduitService.class),
                stockRepository,
                mock(DemandeAchatCritereService.class),
                mock(LivraisonService.class),
                mock(SatisfactionStockService.class),
                mock(FournisseurReponseExcelService.class));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> controller.createForm(7, new ExtendedModelMap()));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
    }

    @Test
    void oldStockActionRedirectsToThePrefilledForm() {
        DemandeAchatController controller = new DemandeAchatController(
                mock(DemandeAchatService.class),
                mock(DepartementService.class),
                mock(ProduitService.class),
                mock(StockRepository.class),
                mock(DemandeAchatCritereService.class),
                mock(LivraisonService.class),
                mock(SatisfactionStockService.class),
                mock(FournisseurReponseExcelService.class));

        assertEquals(
                "redirect:/demandes-achat/new?stockId=7",
                controller.ouvrirFormulaireDepuisStock(7));
    }
}
