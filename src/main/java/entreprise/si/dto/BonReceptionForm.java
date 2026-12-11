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
public class BonReceptionForm {

    private Long id;
    private Long bonLivraisonId;
    private LocalDate dateArrive = LocalDate.now();
    private String motifGeneral;
    private List<Ligne> lignes = new ArrayList<>();

    @Getter
    @Setter
    @NoArgsConstructor
    public static class Ligne {
        private Integer produitId;
        private String produit;
        private BigDecimal quantiteLivree;
        private BigDecimal quantiteDejaRecue;
        private BigDecimal quantiteDisponible;
        private BigDecimal quantiteRecu = BigDecimal.ZERO;
        private String motifDetail;
    }
}
