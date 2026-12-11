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
import entreprise.si.model.DetailBonReception;
import entreprise.si.model.DetailFacture;
import entreprise.si.model.Facture;
import entreprise.si.model.Fournisseur;
import entreprise.si.model.Produit;
import entreprise.si.model.Utilisateur;
import entreprise.si.repository.BonCommandeRepository;
import entreprise.si.repository.BonLivraisonRepository;
import entreprise.si.repository.BonReceptionRepository;
import entreprise.si.repository.FactureRepository;
import entreprise.si.repository.HistoriqueRepository;
import entreprise.si.repository.ProduitRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class FactureServiceTest {

    private final FactureRepository factureRepository = mock(FactureRepository.class);
    private final BonLivraisonRepository bonLivraisonRepository = mock(BonLivraisonRepository.class);
    private final BonReceptionRepository bonReceptionRepository = mock(BonReceptionRepository.class);
    private final HistoriqueRepository historiqueRepository = mock(HistoriqueRepository.class);
    private final ProduitRepository produitRepository = mock(ProduitRepository.class);
    private final BonCommandeRepository bonCommandeRepository = mock(BonCommandeRepository.class);
    private final FactureService service = new FactureService(
            factureRepository, bonLivraisonRepository, bonReceptionRepository, historiqueRepository, produitRepository, bonCommandeRepository);

    @Test
    void refuseValidationSiAucuneReceptionValide() {
        Facture facture = new Facture();
        facture.setId(1L);
        facture.setReference("FAC-TEST-1");
        facture.setStatut("BROUILLON");
        BonLivraison bl = new BonLivraison();
        bl.setId(10L);
        facture.setBonLivraison(bl);
        BonCommande bc = new BonCommande();
        bc.setId(5L);
        Departement dept = new Departement();
        dept.setId(1);
        bc.setDepartement(dept);
        facture.setBonCommande(bc);
        Produit p = new Produit();
        p.setId(100);
        p.setLibelle("Produit A");
        DetailFacture df = new DetailFacture();
        df.setProduit(p);
        df.setQuantiteFacturee(new BigDecimal("2"));
        facture.getDetails().add(df);

        when(factureRepository.findCompletById(1L)).thenReturn(Optional.of(facture));
        when(bonReceptionRepository.findByBonLivraisonIdAndStatutIn(10L, List.of("CONFORME", "PARTIELLEMENT_CONFORME")))
                .thenReturn(List.of());

        assertThrows(IllegalStateException.class, () -> service.valider(1L, new Utilisateur()));
        verify(factureRepository, never()).save(any(Facture.class));
    }

    @Test
    void valideFactureQuandReceptionCouvreQuantites() {
        Facture facture = new Facture();
        facture.setId(2L);
        facture.setReference("FAC-TEST-2");
        facture.setStatut("BROUILLON");
        BonLivraison bl = new BonLivraison();
        bl.setId(20L);
        facture.setBonLivraison(bl);
        BonCommande bc = new BonCommande();
        bc.setId(6L);
        Departement dept = new Departement();
        dept.setId(2);
        bc.setDepartement(dept);
        facture.setBonCommande(bc);
        Produit p = new Produit();
        p.setId(200);
        p.setLibelle("Produit B");
        DetailFacture df = new DetailFacture();
        df.setProduit(p);
        df.setQuantiteFacturee(new BigDecimal("3"));
        facture.getDetails().add(df);

        BonReception br = new BonReception();
        br.setId(30L);
        br.setStatut("CONFORME");
        DetailBonReception dbr = new DetailBonReception();
        dbr.setProduit(p);
        dbr.setQuantiteRecu(new BigDecimal("5"));
        br.getDetails().add(dbr);

        when(factureRepository.findCompletById(2L)).thenReturn(Optional.of(facture));
        when(bonReceptionRepository.findByBonLivraisonIdAndStatutIn(20L, List.of("CONFORME", "PARTIELLEMENT_CONFORME")))
                .thenReturn(List.of(br));
        when(factureRepository.save(any(Facture.class))).thenAnswer(inv -> inv.getArgument(0));

        Facture result = service.valider(2L, new Utilisateur());
        assertEquals("VALIDEE", result.getStatut());
    }
}
