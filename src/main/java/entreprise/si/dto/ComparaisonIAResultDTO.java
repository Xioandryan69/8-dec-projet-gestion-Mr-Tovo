package entreprise.si.dto;

import java.time.LocalDateTime;
import java.util.List;

public record ComparaisonIAResultDTO(
        Long id,
        String synthese,
        List<Integer> criteresSelectionnes,
        List<FournisseurScoreDTO> resultats,
        LocalDateTime dateAnalyse) {
}
