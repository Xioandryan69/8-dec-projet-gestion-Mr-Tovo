package entreprise.si.dto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class FournisseurScoreDTO {

    private Integer fournisseurId;
    private String nomFournisseur;
    private BigDecimal montantTotal;
    private Double scorePrix;
    private Double scoreProximite;
    private Double scoreDelai;
    private Double scoreSpecialite;
    private Double scoreTotal;
    private boolean offreComplete;
    private boolean conforme;
    private Integer nombreProduitsDemandes;
    private Integer nombreProduitsProposes;
    private String ville;
    private String province;
    private List<String> avantages = new ArrayList<>();
    private List<String> avertissements = new ArrayList<>();
    private String justification;
    private Long reponseId;
    private String reponseStatut;
}
