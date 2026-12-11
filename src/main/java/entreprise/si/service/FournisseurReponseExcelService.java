package entreprise.si.service;

import entreprise.si.model.DemandeAchatCritere;
import entreprise.si.model.LigneDemande;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Locale;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.DataValidation;
import org.apache.poi.ss.usermodel.DataValidationConstraint;
import org.apache.poi.ss.usermodel.DataValidationHelper;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Name;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.ss.util.CellRangeAddressList;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

@Service
public class FournisseurReponseExcelService {

    private static final String SHEET_OFFRE = "Offre";
    private static final String SHEET_PRODUITS = "Produits";
    private static final String SHEET_CRITERES = "Criteres";
    private static final String SHEET_OPTIONS = "Options";
    private static final String CRITERIA_OPTIONS = "CriteriaOptions";
    private static final List<String> PRODUCT_HEADERS = List.of(
            "ID ligne", "Produit", "Quantité demandée", "Quantité proposée",
            "Prix unitaire", "Délai livraison (jours)", "Frais de livraison");
    private static final List<String> CRITERIA_HEADERS = List.of(
            "ID ligne", "Produit", "ID critère", "Critère (sélectionner ou saisir)",
            "Valeur demandée", "Réponse fournisseur");

    public byte[] generer(Integer demandeId,
                          String motif,
                          List<LigneDemande> lignes,
                          List<DemandeAchatCritere> criteres) {
        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Sheet offerSheet = workbook.createSheet(SHEET_OFFRE);
            offerSheet.createRow(0).createCell(0).setCellValue("demande_achat_id");
            offerSheet.getRow(0).createCell(1).setCellValue(demandeId);
            offerSheet.createRow(1).createCell(0).setCellValue("motif");
            offerSheet.getRow(1).createCell(1).setCellValue(motif == null ? "" : motif);
            offerSheet.createRow(2).createCell(0).setCellValue("Date de validité (AAAA-MM-JJ)");
            offerSheet.createRow(3).createCell(0)
                    .setCellValue("Complétez les colonnes de réponse. Pour ajouter un critère, ajoutez une ligne "
                            + "dans Criteres avec le nom du produit, le critère et votre réponse.");
            offerSheet.autoSizeColumn(0);
            offerSheet.autoSizeColumn(1);

            Sheet productsSheet = workbook.createSheet(SHEET_PRODUITS);
            writeHeaders(productsSheet, PRODUCT_HEADERS);
            int productRowIndex = 1;
            for (LigneDemande ligne : lignes) {
                Row row = productsSheet.createRow(productRowIndex);
                row.createCell(0).setCellValue(ligne.getId());
                row.createCell(1).setCellValue(ligne.getProduit().getLibelle());
                row.createCell(2).setCellValue(ligne.getQuantite());
                row.createCell(3).setCellValue(ligne.getQuantite());
                row.createCell(6).setCellValue(0);
                productRowIndex++;
            }
            productsSheet.setColumnHidden(0, true);
            formatSheet(productsSheet, PRODUCT_HEADERS.size());

            Sheet criteriaSheet = workbook.createSheet(SHEET_CRITERES);
            writeHeaders(criteriaSheet, CRITERIA_HEADERS);
            int criteriaRowIndex = 1;
            for (LigneDemande ligne : lignes) {
                Integer lineId = ligne.getId();
                for (DemandeAchatCritere critere : criteres) {
                    if (!lineId.equals(critere.getLigneDemande().getId())) {
                        continue;
                    }
                    Row row = criteriaSheet.createRow(criteriaRowIndex++);
                    row.createCell(0).setCellValue(lineId);
                    row.createCell(1).setCellValue(ligne.getProduit().getLibelle());
                    row.createCell(2).setCellValue(critere.getCritere().getId());
                    row.createCell(3).setCellValue(critere.getCritere().getLibelle());
                    row.createCell(4).setCellValue(critere.getValeur());
                }
                for (int extra = 0; extra < 3; extra++) {
                    Row row = criteriaSheet.createRow(criteriaRowIndex++);
                    row.createCell(0).setCellValue(ligne.getId());
                    row.createCell(1).setCellValue(ligne.getProduit().getLibelle());
                }
            }
            addCriterionDropdown(workbook, criteriaSheet, criteres, criteriaRowIndex - 1);
            criteriaSheet.setColumnHidden(0, true);
            criteriaSheet.setColumnHidden(2, true);
            formatSheet(criteriaSheet, CRITERIA_HEADERS.size());

            workbook.write(output);
            return output.toByteArray();
        } catch (IOException exception) {
            throw new IllegalStateException("Impossible de générer le modèle Excel fournisseur.", exception);
        }
    }

    public ReponseImport lire(InputStream input,
                              List<LigneDemande> lignes,
                              List<DemandeAchatCritere> criteres) throws IOException {
        try (Workbook workbook = new XSSFWorkbook(input)) {
            Sheet productsSheet = workbook.getSheet(SHEET_PRODUITS);
            Sheet criteriaSheet = workbook.getSheet(SHEET_CRITERES);
            Sheet offerSheet = workbook.getSheet(SHEET_OFFRE);
            if (productsSheet == null || criteriaSheet == null || offerSheet == null) {
                throw new IllegalArgumentException("Le fichier ne contient pas les onglets attendus du modèle.");
            }
            verifyHeaders(productsSheet, PRODUCT_HEADERS);
            verifyHeaders(criteriaSheet, CRITERIA_HEADERS);

            Map<Integer, LigneDemande> linesById = new HashMap<>();
            for (LigneDemande ligne : lignes) {
                linesById.put(ligne.getId(), ligne);
            }

            Map<Integer, OffreLigne> productResponses = lireProduits(productsSheet, linesById);
            if (!productResponses.keySet().equals(linesById.keySet())) {
                throw new IllegalArgumentException(
                        "Le modèle doit contenir exactement une réponse pour chaque produit demandé.");
            }

            Map<String, DemandeAchatCritere> requestedCriteria = new HashMap<>();
            for (DemandeAchatCritere critere : criteres) {
                requestedCriteria.put(
                        key(critere.getLigneDemande().getId(), critere.getCritere().getId()),
                        critere);
            }
            List<ReponseCritere> criteriaResponses = lireCriteres(
                    criteriaSheet, linesById, requestedCriteria);

            return new ReponseImport(
                    lireDateValidite(offerSheet),
                    new ArrayList<>(productResponses.values()),
                    criteriaResponses);
        }
    }

    private Map<Integer, OffreLigne> lireProduits(Sheet sheet, Map<Integer, LigneDemande> linesById) {
        Map<Integer, OffreLigne> responses = new HashMap<>();
        for (int index = 1; index <= sheet.getLastRowNum(); index++) {
            Row row = sheet.getRow(index);
            if (row == null || estLigneVide(row, PRODUCT_HEADERS.size())) {
                continue;
            }
            int lineId = lireEntier(row.getCell(0), "id_ligne", index);
            LigneDemande ligne = linesById.get(lineId);
            if (ligne == null) {
                throw new IllegalArgumentException("La ligne " + (index + 1)
                        + " référence un produit qui ne fait pas partie de cette demande fournisseur. "
                        + "Téléchargez et remplissez le modèle Excel lié à cet envoi.");
            }
            if (!ligne.getProduit().getLibelle().equals(lireTexte(row.getCell(1)))
                    || ligne.getQuantite() != lireEntier(
                            row.getCell(2), "quantite_demandee", index)) {
                throw new IllegalArgumentException(
                        "Les informations du produit demandé ne correspondent plus au modèle d'origine.");
            }
            BigDecimal quantite = lireDecimal(
                    row.getCell(3),
                    "quantite_proposee",
                    index,
                    BigDecimal.valueOf(ligne.getQuantite()));
            BigDecimal prix = lireDecimal(row.getCell(4), "prix_unitaire", index);
            BigDecimal frais = lireDecimal(row.getCell(6), "prix_livraison", index, BigDecimal.ZERO);
            Integer delai = lireEntierOptionnel(row.getCell(5), "delai_livraison_jours", index);
            if (quantite.signum() <= 0 || prix.signum() < 0 || frais.signum() < 0
                    || (delai != null && delai < 0)) {
                throw new IllegalArgumentException("Quantités, prix, frais et délais doivent être positifs.");
            }
            if (responses.putIfAbsent(lineId, new OffreLigne(
                    lineId, quantite, prix, delai, frais)) != null) {
                throw new IllegalArgumentException("Une ligne produit apparaît plusieurs fois dans le modèle.");
            }
        }
        return responses;
    }

    private List<ReponseCritere> lireCriteres(Sheet sheet,
                                               Map<Integer, LigneDemande> linesById,
                                               Map<String, DemandeAchatCritere> requestedCriteria) {
        List<ReponseCritere> responses = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        Map<String, Integer> lineIdsByProduct = new HashMap<>();
        Set<String> duplicateProductLabels = new HashSet<>();
        for (LigneDemande ligne : linesById.values()) {
            String label = ligne.getProduit().getLibelle();
            if (lineIdsByProduct.putIfAbsent(label, ligne.getId()) != null) {
                duplicateProductLabels.add(label);
            }
        }
        for (int index = 1; index <= sheet.getLastRowNum(); index++) {
            Row row = sheet.getRow(index);
            if (row == null || estLigneVide(row, CRITERIA_HEADERS.size())) {
                continue;
            }
            String productLabel = lireTexte(row.getCell(1));
            Integer lineId = lireEntierOptionnel(row.getCell(0), "id_ligne", index);
            if (lineId == null && !productLabel.isBlank()) {
                if (duplicateProductLabels.contains(productLabel)) {
                    throw new IllegalArgumentException(
                            "Ajoutez un critère en utilisant les lignes préremplies pour ce produit.");
                }
                lineId = lineIdsByProduct.get(productLabel);
            }
            if (lineId == null) {
                throw new IllegalArgumentException("Un critère doit être associé à un produit demandé.");
            }
            if (!linesById.containsKey(lineId)) {
                throw new IllegalArgumentException("Critère associé à une ligne produit inconnue.");
            }
            if (!linesById.get(lineId).getProduit().getLibelle().equals(productLabel)) {
                throw new IllegalArgumentException(
                        "Le produit associé à un critère ne correspond pas au modèle d'origine.");
            }
            Integer criterionId = lireEntierOptionnel(row.getCell(2), "id_critere", index);
            String label = lireTexte(row.getCell(3));
            String requestedValue = lireTexte(row.getCell(4));
            String response = lireTexte(row.getCell(5));
            if (label.isBlank() && response.isBlank() && criterionId == null) {
                if (!requestedValue.isBlank()) {
                    throw new IllegalArgumentException("La colonne de valeur demandée du modèle a été modifiée.");
                }
                continue;
            }
            if (label.isBlank() || response.isBlank()) {
                throw new IllegalArgumentException(
                        "Chaque critère fournisseur saisi doit avoir un nom et une réponse.");
            }
            if (criterionId != null) {
                DemandeAchatCritere expected = requestedCriteria.get(key(lineId, criterionId));
                if (expected == null
                        || !expected.getCritere().getLibelle().equals(label.trim())
                        || !expected.getValeur().equals(requestedValue)) {
                    throw new IllegalArgumentException(
                            "Le modèle contient un critère de demande inconnu ou modifié.");
                }
            } else if (!requestedValue.isBlank()) {
                throw new IllegalArgumentException("La valeur demandée d'un nouveau critère doit rester vide.");
            }
            String normalizedLabel = label.trim().toLowerCase(Locale.ROOT);
            String duplicateKey = key(lineId, "label:" + normalizedLabel);
            if (!seen.add(duplicateKey)) {
                throw new IllegalArgumentException("Un critère est renseigné plusieurs fois pour le même produit.");
            }
            if (criterionId != null && !seen.add(key(lineId, criterionId))) {
                throw new IllegalArgumentException("Un critère est renseigné plusieurs fois pour le même produit.");
            }
            responses.add(new ReponseCritere(lineId, criterionId, label.trim(), response.trim()));
        }
        for (Map.Entry<String, DemandeAchatCritere> requestedCriterion : requestedCriteria.entrySet()) {
            String[] parts = requestedCriterion.getKey().split(":", 2);
            if (!seen.contains(key(Integer.parseInt(parts[0]), Integer.parseInt(parts[1])))) {
                throw new IllegalArgumentException("Une ligne de critère demandé a été supprimée du modèle.");
            }
        }
        return responses;
    }

    private LocalDate lireDateValidite(Sheet sheet) {
        Cell cell = sheet.getRow(2) == null ? null : sheet.getRow(2).getCell(1);
        if (cell == null || cell.getCellType() == CellType.BLANK) {
            return null;
        }
        if (cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)) {
            return cell.getDateCellValue().toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        }
        String text = lireTexte(cell).trim();
        if (text.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(text);
        } catch (java.time.format.DateTimeParseException exception) {
            throw new IllegalArgumentException("La date de validité doit être au format AAAA-MM-JJ.");
        }
    }

    private void writeHeaders(Sheet sheet, List<String> headers) {
        Row row = sheet.createRow(0);
        for (int i = 0; i < headers.size(); i++) {
            row.createCell(i).setCellValue(headers.get(i));
        }
    }

    private void verifyHeaders(Sheet sheet, List<String> expected) {
        Row row = sheet.getRow(0);
        if (row == null) {
            throw new IllegalArgumentException("Un onglet du modèle ne contient pas ses colonnes.");
        }
        for (int column = 0; column < expected.size(); column++) {
            if (!expected.get(column).equals(lireTexte(row.getCell(column)))) {
                throw new IllegalArgumentException("Les colonnes du modèle Excel ont été modifiées.");
            }
        }
    }

    private void formatSheet(Sheet sheet, int columns) {
        sheet.createFreezePane(0, 1);
        Font headerFont = sheet.getWorkbook().createFont();
        headerFont.setBold(true);
        headerFont.setColor(IndexedColors.WHITE.getIndex());
        var headerStyle = sheet.getWorkbook().createCellStyle();
        headerStyle.setFont(headerFont);
        headerStyle.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        Row header = sheet.getRow(0);
        for (int column = 0; column < columns; column++) {
            header.getCell(column).setCellStyle(headerStyle);
        }
        if (sheet.getLastRowNum() > 0) {
            sheet.setAutoFilter(new CellRangeAddress(0, sheet.getLastRowNum(), 0, columns - 1));
        }
        for (int column = 0; column < columns; column++) {
            if (!sheet.isColumnHidden(column)) {
                sheet.autoSizeColumn(column);
            }
        }
    }

    private void addCriterionDropdown(Workbook workbook,
                                      Sheet criteriaSheet,
                                      List<DemandeAchatCritere> criteres,
                                      int lastRow) {
        List<String> options = criteres.stream()
                .map(critere -> critere.getCritere().getLibelle())
                .filter(libelle -> libelle != null && !libelle.isBlank())
                .distinct()
                .sorted()
                .toList();
        if (options.isEmpty() || lastRow < 1) {
            return;
        }

        Sheet optionsSheet = workbook.createSheet(SHEET_OPTIONS);
        for (int index = 0; index < options.size(); index++) {
            optionsSheet.createRow(index).createCell(0).setCellValue(options.get(index));
        }
        workbook.setSheetHidden(workbook.getSheetIndex(optionsSheet), true);
        Name optionsName = workbook.createName();
        optionsName.setNameName(CRITERIA_OPTIONS);
        optionsName.setRefersToFormula("'" + SHEET_OPTIONS + "'!$A$1:$A$" + options.size());

        DataValidationHelper helper = criteriaSheet.getDataValidationHelper();
        DataValidationConstraint constraint = helper.createFormulaListConstraint(CRITERIA_OPTIONS);
        CellRangeAddressList cells = new CellRangeAddressList(1, lastRow, 3, 3);
        DataValidation validation = helper.createValidation(constraint, cells);
        validation.setShowErrorBox(false);
        criteriaSheet.addValidationData(validation);
    }

    private boolean estLigneVide(Row row, int columns) {
        for (int column = 0; column < columns; column++) {
            Cell cell = row.getCell(column);
            if (cell != null && cell.getCellType() != CellType.BLANK
                    && !lireTexte(cell).isBlank()) {
                return false;
            }
        }
        return true;
    }

    private String lireTexte(Cell cell) {
        if (cell == null) {
            return "";
        }
        return switch (cell.getCellType()) {
            case STRING -> cell.getStringCellValue();
            case NUMERIC -> DateUtil.isCellDateFormatted(cell)
                    ? cell.getLocalDateTimeCellValue().toLocalDate().toString()
                    : BigDecimal.valueOf(cell.getNumericCellValue()).stripTrailingZeros().toPlainString();
            case BOOLEAN -> Boolean.toString(cell.getBooleanCellValue());
            case FORMULA -> cell.getCellFormula();
            default -> "";
        };
    }

    private BigDecimal lireDecimal(Cell cell, String name, int rowIndex) {
        return lireDecimal(cell, name, rowIndex, null);
    }

    private BigDecimal lireDecimal(Cell cell, String name, int rowIndex, BigDecimal defaultValue) {
        String value = lireTexte(cell).trim().replace(',', '.');
        if (value.isBlank() && defaultValue != null) {
            return defaultValue;
        }
        try {
            return new BigDecimal(value);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(
                    "Valeur numérique invalide pour " + name + " à la ligne " + (rowIndex + 1) + ".");
        }
    }

    private int lireEntier(Cell cell, String name, int rowIndex) {
        Integer value = lireEntierOptionnel(cell, name, rowIndex);
        if (value == null) {
            throw new IllegalArgumentException(
                    "Valeur manquante pour " + name + " à la ligne " + (rowIndex + 1) + ".");
        }
        return value;
    }

    private Integer lireEntierOptionnel(Cell cell, String name, int rowIndex) {
        String value = lireTexte(cell).trim();
        if (value.isBlank()) {
            return null;
        }
        try {
            return new BigDecimal(value).intValueExact();
        } catch (ArithmeticException | NumberFormatException exception) {
            throw new IllegalArgumentException(
                    "Valeur entière invalide pour " + name + " à la ligne " + (rowIndex + 1) + ".");
        }
    }

    private String key(Object first, Object second) {
        return first + ":" + second;
    }

    public record OffreLigne(
            Integer ligneDemandeId,
            BigDecimal quantiteProposee,
            BigDecimal prixUnitaire,
            Integer delaiLivraisonJours,
            BigDecimal prixLivraison) {
    }

    public record ReponseCritere(
            Integer ligneDemandeId,
            Integer critereId,
            String critere,
            String valeur) {
    }

    public record ReponseImport(
            LocalDate dateValidite,
            List<OffreLigne> lignes,
            List<ReponseCritere> criteres) {
    }
}
