package entreprise.si.service;

import entreprise.si.dto.FournisseurScoreDTO;
import entreprise.si.model.Categorie;
import entreprise.si.model.CategorieFournisseur;
import entreprise.si.model.Critere;
import entreprise.si.model.DemandeAchat;
import entreprise.si.model.DemandeAchatCritere;
import entreprise.si.model.Departement;
import entreprise.si.model.DetailFournisseurReponse;
import entreprise.si.model.Fournisseur;
import entreprise.si.model.FournisseurDemande;
import entreprise.si.model.FournisseurReponse;
import entreprise.si.model.FournisseurReponseCritere;
import entreprise.si.model.LigneDemande;
import entreprise.si.model.Province;
import entreprise.si.model.Produit;
import entreprise.si.model.Ville;
import entreprise.si.repository.DemandeAchatRepository;
import entreprise.si.repository.FournisseurDemandeRepository;
import entreprise.si.repository.FournisseurReponseCritereRepository;
import entreprise.si.repository.FournisseurReponseRepository;
import entreprise.si.repository.FournisseurRepository;
import entreprise.si.repository.LigneDemandeRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FournisseurCritereServiceTest {

    @Mock
    private DemandeAchatRepository demandeAchatRepository;

    @Mock
    private LigneDemandeRepository ligneDemandeRepository;

    @Mock
    private FournisseurDemandeRepository fournisseurDemandeRepository;

    @Mock
    private FournisseurRepository fournisseurRepository;

    @Mock
    private FournisseurReponseRepository fournisseurReponseRepository;

    @Mock
    private FournisseurReponseCritereRepository fournisseurReponseCritereRepository;

    @InjectMocks
    private FournisseurCritereService service;

    @Test
    void classeLesOffresAvecLesScoresEtLesReglesDeProximite() {
        DemandeAchat demande = demande(42);
        LigneDemande ligne = ligne(500, 2, 20, 1);
        Critere critereDelai = critere(3, "Délai de livraison");
        ligne.setCriteres(new ArrayList<>(List.of(demandeCritere(ligne, critereDelai, "10 jours"))));

        Fournisseur local = fournisseur(1, "Local", "NORMAL", ville(10, province(1)));
        ajouterCategorie(local, 1);
        Fournisseur autreProvince = fournisseur(2, "Autre province", "NORMAL", ville(11, province(2)));
        Fournisseur sansReponse = fournisseur(3, "Sans réponse", "NORMAL", ville(10, province(1)));
        ajouterCategorie(sansReponse, 1);

        FournisseurDemande demandeLocale = sollicitation(100, local);
        FournisseurDemande demandeAutreProvince = sollicitation(200, autreProvince);
        FournisseurDemande demandeSansReponse = sollicitation(300, sansReponse);
        FournisseurReponse reponseLocale = reponse(1000, demandeLocale, ligne, 1100);
        FournisseurReponse reponseAutreProvince =
                reponse(2000, demandeAutreProvince, ligne, 2200);

        when(demandeAchatRepository.findContexteEvaluationById(42)).thenReturn(Optional.of(demande));
        when(ligneDemandeRepository.findCompletesByDemandeId(42)).thenReturn(List.of(ligne));
        when(fournisseurDemandeRepository.findSolicitationsByDemandeId(42))
                .thenReturn(List.of(demandeLocale, demandeAutreProvince, demandeSansReponse));
        when(fournisseurRepository.findWithCategoriesByIdIn(anyList()))
                .thenReturn(List.of(local, autreProvince, sansReponse));
        when(fournisseurReponseRepository.findByDemandeIdAvecLignes(42))
                .thenReturn(List.of(reponseLocale, reponseAutreProvince));
        when(fournisseurReponseCritereRepository.findByDetailReponseIds(List.of(1100, 2200)))
                .thenReturn(List.of(
                        reponseCritere(1100, 1, "100"),
                        reponseCritere(1100, 3, "5 jours"),
                        reponseCritere(2200, 1, "200"),
                        reponseCritere(2200, 3, "10 jours")));

        DemandeAchat demandeAevaluer = new DemandeAchat();
        demandeAevaluer.setId(42);
        List<FournisseurScoreDTO> resultats = service.evaluerFournisseurs(demandeAevaluer);

        assertEquals(3, resultats.size());
        assertEquals("Local", resultats.get(0).getNomFournisseur());
        assertEquals(100.0, resultats.get(0).getScorePrix());
        assertEquals(100.0, resultats.get(0).getScoreProximite());
        assertEquals(100.0, resultats.get(0).getScoreDelai());
        assertEquals(100.0, resultats.get(0).getScoreSpecialite());
        assertEquals(100.0, resultats.get(0).getScoreTotal());
        assertEquals("Autre province", resultats.get(1).getNomFournisseur());
        assertEquals(20.0, resultats.get(1).getScoreProximite());
        assertEquals("Sans réponse", resultats.get(2).getNomFournisseur());
        assertEquals(false, resultats.get(2).isOffreComplete());
        verify(fournisseurRepository).findWithCategoriesByIdIn(List.of(1, 2, 3));
    }

    @Test
    void refuseUneDemandeSansIdentifiant() {
        assertThrows(IllegalArgumentException.class, () -> service.evaluerFournisseurs(new DemandeAchat()));
        verify(demandeAchatRepository, org.mockito.Mockito.never()).findContexteEvaluationById(0);
    }

    private DemandeAchat demande(int id) {
        Province province = province(1);
        Ville ville = ville(10, province);
        Departement departement = new Departement();
        departement.setVille(ville);
        DemandeAchat demande = new DemandeAchat();
        demande.setId(id);
        demande.setDepartement(departement);
        return demande;
    }

    private LigneDemande ligne(int id, int quantite, int produitId, int categorieId) {
        Categorie categorie = new Categorie();
        categorie.setId(categorieId);
        Produit produit = new Produit();
        produit.setId(produitId);
        produit.setLibelle("Produit test");
        produit.setCategorie(categorie);
        LigneDemande ligne = new LigneDemande();
        ligne.setId(id);
        ligne.setQuantite(quantite);
        ligne.setProduit(produit);
        return ligne;
    }

    private Fournisseur fournisseur(int id, String nom, String risque, Ville ville) {
        Fournisseur fournisseur = new Fournisseur();
        fournisseur.setId(id);
        fournisseur.setNom(nom);
        fournisseur.setStatutRisque(risque);
        fournisseur.setVille(ville);
        return fournisseur;
    }

    private FournisseurDemande sollicitation(int id, Fournisseur fournisseur) {
        FournisseurDemande sollicitation = new FournisseurDemande();
        sollicitation.setId(id);
        sollicitation.setStatut("REPONDU");
        sollicitation.setFournisseur(fournisseur);
        return sollicitation;
    }

    private FournisseurReponse reponse(int id,
                                       FournisseurDemande sollicitation,
                                       LigneDemande ligne,
                                       int detailId) {
        FournisseurReponse reponse = new FournisseurReponse();
        reponse.setId(id);
        reponse.setStatut("RECUE");
        reponse.setFournisseurDemande(sollicitation);
        DetailFournisseurReponse detail = new DetailFournisseurReponse();
        detail.setId(detailId);
        detail.setLigneDemande(ligne);
        detail.setStatut("PROPOSE");
        reponse.setLignes(new ArrayList<>(List.of(detail)));
        return reponse;
    }

    private FournisseurReponseCritere reponseCritere(int detailId, int critereId, String valeur) {
        DetailFournisseurReponse detail = new DetailFournisseurReponse();
        detail.setId(detailId);
        FournisseurReponseCritere critereReponse = new FournisseurReponseCritere();
        critereReponse.setDetailFournisseurReponse(detail);
        critereReponse.setCritere(critere(critereId, critereId == 1 ? "Prix" : "Délai de livraison"));
        critereReponse.setValeur(valeur);
        return critereReponse;
    }

    private DemandeAchatCritere demandeCritere(LigneDemande ligne, Critere critere, String valeur) {
        DemandeAchatCritere demandeCritere = new DemandeAchatCritere();
        demandeCritere.setLigneDemande(ligne);
        demandeCritere.setCritere(critere);
        demandeCritere.setValeur(valeur);
        return demandeCritere;
    }

    private Critere critere(int id, String libelle) {
        Critere critere = new Critere();
        critere.setId(id);
        critere.setLibelle(libelle);
        return critere;
    }

    private Ville ville(int id, Province province) {
        Ville ville = new Ville();
        ville.setId(id);
        ville.setProvince(province);
        return ville;
    }

    private Province province(int id) {
        Province province = new Province();
        province.setId(id);
        return province;
    }

    private void ajouterCategorie(Fournisseur fournisseur, int categorieId) {
        Categorie categorie = new Categorie();
        categorie.setId(categorieId);
        CategorieFournisseur lien = new CategorieFournisseur();
        lien.setCategorie(categorie);
        lien.setFournisseur(fournisseur);
        fournisseur.getCategories().add(lien);
    }
}
