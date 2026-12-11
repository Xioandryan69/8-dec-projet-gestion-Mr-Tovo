package entreprise.si.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entreprise.si.model.Critere;
import entreprise.si.model.DemandeAchatCritere;
import entreprise.si.model.LigneDemande;
import entreprise.si.model.Produit;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.util.List;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

class FournisseurReponseExcelServiceTest {

    private final FournisseurReponseExcelService service = new FournisseurReponseExcelService();

    @Test
    void generePuisLitOffreEtCriteresFournisseur() throws Exception {
        LigneDemande ligne = ligne(31, 8, "Ordinateur");
        DemandeAchatCritere critere = critere(ligne, 8, "Garantie", "2 ans");
        byte[] modele = service.generer(4, "Equipement", List.of(ligne), List.of(critere));

        byte[] rempli;
        try (Workbook workbook = new XSSFWorkbook(new ByteArrayInputStream(modele));
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            workbook.getSheet("Produits").getRow(1).createCell(3).setCellValue(8);
            workbook.getSheet("Produits").getRow(1).createCell(4).setCellValue(1250.50);
            workbook.getSheet("Produits").getRow(1).createCell(5).setCellValue(6);
            workbook.getSheet("Produits").getRow(1).createCell(6).setCellValue(50);
            workbook.getSheet("Offre").getRow(2).createCell(1).setCellValue("2027-01-31");
            workbook.getSheet("Criteres").getRow(1).createCell(5).setCellValue("3 ans");
            workbook.getSheet("Criteres").getRow(2).createCell(0).setBlank();
            workbook.getSheet("Criteres").getRow(2).createCell(3).setCellValue("Service après-vente");
            workbook.getSheet("Criteres").getRow(2).createCell(5).setCellValue("24 heures");
            workbook.write(output);
            rempli = output.toByteArray();
        }

        FournisseurReponseExcelService.ReponseImport resultat = service.lire(
                new ByteArrayInputStream(rempli), List.of(ligne), List.of(critere));

        assertEquals("2027-01-31", resultat.dateValidite().toString());
        assertEquals(new BigDecimal("8"), resultat.lignes().getFirst().quantiteProposee());
        assertEquals(new BigDecimal("1250.5"), resultat.lignes().getFirst().prixUnitaire());
        assertEquals(6, resultat.lignes().getFirst().delaiLivraisonJours());
        assertEquals(new BigDecimal("50"), resultat.lignes().getFirst().prixLivraison());
        assertEquals(2, resultat.criteres().size());
        assertEquals(8, resultat.criteres().getFirst().critereId());
        assertEquals("3 ans", resultat.criteres().getFirst().valeur());
        assertEquals(null, resultat.criteres().getLast().critereId());
        assertEquals("Service après-vente", resultat.criteres().getLast().critere());
    }

    @Test
    void refuseLeModeleSansQuantiteOfferte() throws Exception {
        LigneDemande ligne = ligne(31, 8, "Ordinateur");
        byte[] modele = service.generer(4, "Equipement", List.of(ligne), List.of());

        try (Workbook workbook = new XSSFWorkbook(new ByteArrayInputStream(modele));
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            workbook.getSheet("Produits").getRow(1).createCell(3).setCellValue(0);
            workbook.getSheet("Produits").getRow(1).createCell(4).setCellValue(0);
            workbook.write(output);

            assertThrows(IllegalArgumentException.class,
                    () -> service.lire(new ByteArrayInputStream(output.toByteArray()), List.of(ligne), List.of()));
        }
    }

    @Test
    void utiliseLaQuantiteDemandeeSiLaQuantiteProposeeEstLaiseeVide() throws Exception {
        LigneDemande ligne = ligne(31, 8, "Ordinateur");
        byte[] modele = service.generer(4, "Equipement", List.of(ligne), List.of());

        try (Workbook workbook = new XSSFWorkbook(new ByteArrayInputStream(modele));
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            var produits = workbook.getSheet("Produits");
            assertEquals(5, (int) produits.getRow(1).getCell(3).getNumericCellValue());
            produits.getRow(1).getCell(3).setBlank();
            produits.getRow(1).createCell(4).setCellValue(1250);
            workbook.write(output);

            var resultat = service.lire(
                    new ByteArrayInputStream(output.toByteArray()), List.of(ligne), List.of());

            assertEquals(new BigDecimal("5"), resultat.lignes().getFirst().quantiteProposee());
        }
    }

    @Test
    void expliqueQuandLeModeleContientUnProduitNonDemandeAuFournisseur() throws Exception {
        LigneDemande ligneDemande = ligne(31, 8, "Ordinateur");
        LigneDemande ligneHorsDemandeFournisseur = ligne(32, 9, "Ecran");
        byte[] modele = service.generer(
                4, "Equipement", List.of(ligneDemande, ligneHorsDemandeFournisseur), List.of());

        try (Workbook workbook = new XSSFWorkbook(new ByteArrayInputStream(modele));
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            workbook.getSheet("Produits").getRow(1).createCell(3).setCellValue(5);
            workbook.getSheet("Produits").getRow(1).createCell(4).setCellValue(10);
            workbook.getSheet("Produits").getRow(2).createCell(3).setCellValue(5);
            workbook.getSheet("Produits").getRow(2).createCell(4).setCellValue(10);
            workbook.write(output);

            IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                    () -> service.lire(new ByteArrayInputStream(output.toByteArray()),
                            List.of(ligneDemande), List.of()));
            assertTrue(exception.getMessage().contains(
                    "Téléchargez et remplissez le modèle Excel lié à cet envoi."));
        }
    }

    @Test
    void regroupeLesCriteresSousChaqueLigneEtAjouteLeModeleDeReponse() throws Exception {
        LigneDemande premierProduit = ligne(31, 8, "Ordinateur");
        LigneDemande secondProduit = ligne(32, 9, "Ecran");
        DemandeAchatCritere criterePremier = critere(premierProduit, 8, "Garantie", "2 ans");
        DemandeAchatCritere critereSecond = critere(secondProduit, 9, "Résolution", "4K");

        byte[] modele = service.generer(
                4,
                "Equipement",
                List.of(premierProduit, secondProduit),
                List.of(critereSecond, criterePremier));

        try (Workbook workbook = new XSSFWorkbook(new ByteArrayInputStream(modele))) {
            var products = workbook.getSheet("Produits");
            assertEquals("Quantité proposée", products.getRow(0).getCell(3).getStringCellValue());
            assertEquals("Prix unitaire", products.getRow(0).getCell(4).getStringCellValue());
            assertEquals("Délai livraison (jours)", products.getRow(0).getCell(5).getStringCellValue());
            assertEquals("Frais de livraison", products.getRow(0).getCell(6).getStringCellValue());
            assertEquals(5, (int) products.getRow(1).getCell(2).getNumericCellValue());

            var criteria = workbook.getSheet("Criteres");
            assertEquals(31, (int) criteria.getRow(1).getCell(0).getNumericCellValue());
            assertEquals("Garantie", criteria.getRow(1).getCell(3).getStringCellValue());
            assertEquals("Ordinateur", criteria.getRow(2).getCell(1).getStringCellValue());
            assertEquals(32, (int) criteria.getRow(5).getCell(0).getNumericCellValue());
            assertEquals("Résolution", criteria.getRow(5).getCell(3).getStringCellValue());
            assertTrue(((XSSFSheet) criteria).getDataValidations().size() > 0);
            assertTrue(workbook.isSheetHidden(workbook.getSheetIndex("Options")));
            assertEquals("Garantie",
                    workbook.getSheet("Options").getRow(0).getCell(0).getStringCellValue());
            assertEquals("Résolution",
                    workbook.getSheet("Options").getRow(1).getCell(0).getStringCellValue());
        }
    }

    private LigneDemande ligne(int lineId, int productId, String label) {
        Produit produit = new Produit();
        produit.setId(productId);
        produit.setLibelle(label);
        LigneDemande ligne = new LigneDemande();
        ligne.setId(lineId);
        ligne.setProduit(produit);
        ligne.setQuantite(5);
        return ligne;
    }

    private DemandeAchatCritere critere(LigneDemande ligne, int id, String label, String requestedValue) {
        Critere critere = new Critere();
        critere.setId(id);
        critere.setLibelle(label);
        DemandeAchatCritere demandeCritere = new DemandeAchatCritere();
        demandeCritere.setLigneDemande(ligne);
        demandeCritere.setCritere(critere);
        demandeCritere.setValeur(requestedValue);
        return demandeCritere;
    }
}
