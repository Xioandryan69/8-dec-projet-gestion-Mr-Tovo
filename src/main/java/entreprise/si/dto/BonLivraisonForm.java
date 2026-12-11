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
public class BonLivraisonForm {

    private Long id;
    private Long bonCommandeId;
    private LocalDate dateLivraison = LocalDate.now();
    private String observation;
    private List<Ligne> lignes = new ArrayList<>();

    @Getter
    @Setter
    @NoArgsConstructor
    public static class Ligne {
        private Long detailBonCommandeId;
        private String produit;
        private BigDecimal quantiteCommandee;
        private BigDecimal quantiteDejaLivree;
        private BigDecimal quantiteDisponible;
        private BigDecimal quantiteLivree = BigDecimal.ZERO;
    }
}
