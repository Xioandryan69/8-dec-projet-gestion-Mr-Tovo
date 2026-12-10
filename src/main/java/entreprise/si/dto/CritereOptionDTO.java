package entreprise.si.dto;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class CritereOptionDTO {

    private Integer id;
    private String libelle;
    private List<String> valeursParProduit;
}
