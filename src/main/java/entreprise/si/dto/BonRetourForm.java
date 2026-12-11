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
public class BonRetourForm {

    private Long id;
    private Long bonLivraisonId;
    private Long bonReceptionId;
    private LocalDate dateRetour = LocalDate.now();
    private String motifGeneral;
    private List<Ligne> lignes = new ArrayList<>();

    @Getter
    @Setter
    @NoArgsConstructor
    public static class Ligne {
        private Integer produitId;
        private String produit;
        private BigDecimal quantiteLivree;
        private BigDecimal quantiteRecue;
        private BigDecimal quantiteDejaRetournee;
        private BigDecimal quantiteDisponible;
        private BigDecimal quantiteRetournee = BigDecimal.ZERO;
        private String motifDetail;
    }
}
