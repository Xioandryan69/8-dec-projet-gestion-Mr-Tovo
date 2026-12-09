package entreprise.si.controller.form;

import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class DemandeAchatForm {

    private Integer id;
    private Integer departementId;
    private Integer utilisateurId;
    private String motif;
    private List<LigneDemandeForm> lignes = new ArrayList<>(List.of(new LigneDemandeForm()));
}
