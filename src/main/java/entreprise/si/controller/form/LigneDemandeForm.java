package entreprise.si.controller.form;

import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class LigneDemandeForm {

    private Integer produitId;
    private Integer quantiteDemandee;
    private List<CritereForm> criteres = new ArrayList<>(List.of(new CritereForm()));
}
