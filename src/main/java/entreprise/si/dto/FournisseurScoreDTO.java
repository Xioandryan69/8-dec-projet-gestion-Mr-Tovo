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
    private Double scoreTotal;
    private Integer rang;
    private boolean offreComplete;
    private List<CritereEvaluationDTO> criteres = new ArrayList<>();
    private List<String> avantages = new ArrayList<>();
    private List<String> avertissements = new ArrayList<>();
    private String justification;
    private Long reponseId;
    private String reponseStatut;
}
