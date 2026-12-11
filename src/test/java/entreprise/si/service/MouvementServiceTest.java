package entreprise.si.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import entreprise.si.model.Departement;
import entreprise.si.model.DetailMouvement;
import entreprise.si.model.Historique;
import entreprise.si.model.Mouvement;
import entreprise.si.model.Produit;
import entreprise.si.model.Role;
import entreprise.si.model.Stock;
import entreprise.si.model.Utilisateur;
import entreprise.si.repository.DetailMouvementRepository;
import entreprise.si.repository.HistoriqueRepository;
import entreprise.si.repository.MouvementRepository;
import entreprise.si.repository.StockRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class MouvementServiceTest {

    private MouvementRepository mouvementRepository;
    private DetailMouvementRepository detailMouvementRepository;
    private StockRepository stockRepository;
    private HistoriqueRepository historiqueRepository;
    private MouvementService service;

    @BeforeEach
    void setUp() {
        mouvementRepository = mock(MouvementRepository.class);
        detailMouvementRepository = mock(DetailMouvementRepository.class);
        stockRepository = mock(StockRepository.class);
        historiqueRepository = mock(HistoriqueRepository.class);
        service = new MouvementService(
                mouvementRepository, detailMouvementRepository, stockRepository, historiqueRepository);
    }

    @Test
    void refuseUnValidateurSansRoleAutorise() {
        Utilisateur utilisateur = new Utilisateur();
        Role role = new Role();
        role.setLibelle("UTILISATEUR");
        utilisateur.setRole(role);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class, () -> service.valider(1, utilisateur));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(mouvementRepository, never()).findByIdForUpdate(1);
    }

    @Test
    void refuseUneSortieQuiDepasseLeStockDisponible() {
        Departement departement = new Departement();
        departement.setId(7);
        Produit produit = new Produit();
        produit.setId(11);
        produit.setLibelle("Papier A4");

        Mouvement mouvement = new Mouvement();
        mouvement.setId(1);
        mouvement.setType("SORTIE");
        mouvement.setStatut("BROUILLON");
        mouvement.setDepartement(departement);

        DetailMouvement detail = new DetailMouvement();
        detail.setProduit(produit);
        detail.setQuantite(6);

        Stock stock = new Stock();
        stock.setQuantite(5);

        when(mouvementRepository.findByIdForUpdate(1)).thenReturn(Optional.of(mouvement));
        when(detailMouvementRepository.findByMouvementId(1)).thenReturn(List.of(detail));
        when(stockRepository.findByProduitIdAndDepartementIdForUpdate(11, 7))
                .thenReturn(Optional.of(stock));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class, () -> service.valider(1, utilisateurAvecRole("GESTIONNAIRE")));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        assertEquals(5, stock.getQuantite());
        verify(stockRepository, never()).save(any(Stock.class));
        verify(historiqueRepository, never()).save(any(Historique.class));
    }

    @Test
    void valideUnTransfertEtTraceLesDeuxEffetsSurLeStock() {
        Departement source = new Departement();
        source.setId(7);
        Departement destination = new Departement();
        destination.setId(8);
        Produit produit = new Produit();
        produit.setId(11);

        Mouvement mouvement = new Mouvement();
        mouvement.setId(2);
        mouvement.setReference("MVT-002");
        mouvement.setType("TRANSFERT");
        mouvement.setStatut("BROUILLON");
        mouvement.setDepartement(source);
        mouvement.setDepartementDestination(destination);

        DetailMouvement detail = new DetailMouvement();
        detail.setProduit(produit);
        detail.setQuantite(3);

        Stock stockSource = new Stock();
        stockSource.setQuantite(10);
        Stock stockDestination = new Stock();
        stockDestination.setQuantite(2);

        when(mouvementRepository.findByIdForUpdate(2)).thenReturn(Optional.of(mouvement));
        when(detailMouvementRepository.findByMouvementId(2)).thenReturn(List.of(detail));
        when(stockRepository.findByProduitIdAndDepartementIdForUpdate(11, 7))
                .thenReturn(Optional.of(stockSource));
        when(stockRepository.findByProduitIdAndDepartementIdForUpdate(11, 8))
                .thenReturn(Optional.of(stockDestination));
        when(mouvementRepository.save(any(Mouvement.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Mouvement resultat = service.valider(2, utilisateurAvecRole("GESTIONNAIRE"));

        assertEquals("VALIDE", resultat.getStatut());
        assertEquals(7, stockSource.getQuantite());
        assertEquals(5, stockDestination.getQuantite());
        verify(stockRepository, org.mockito.Mockito.times(2)).save(any(Stock.class));
        verify(historiqueRepository, org.mockito.Mockito.times(2)).save(any(Historique.class));
    }

    private Utilisateur utilisateurAvecRole(String libelle) {
        Role role = new Role();
        role.setLibelle(libelle);
        Utilisateur utilisateur = new Utilisateur();
        utilisateur.setRole(role);
        return utilisateur;
    }
}
