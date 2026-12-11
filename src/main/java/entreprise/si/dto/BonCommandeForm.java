package entreprise.si.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class BonCommandeForm {

    private Long id;
    private Long reponseId;
    private Integer demandeId;
    private Integer fournisseurId;
    private LocalDate dateCommande = LocalDate.now();
    private LocalDate dateArriver;
    private String observation;
    private List<Ligne> lignes = new ArrayList<>();

    @Getter
    @Setter
    @NoArgsConstructor
    public static class Ligne {
        private Integer produitId;
        private boolean selectionnee;
        private BigDecimal quantite;
        private BigDecimal prixUnitaire;
    }
}
