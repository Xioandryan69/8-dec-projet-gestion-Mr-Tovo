package entreprise.si.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "fournisseur_comparaisons_ia")
@Getter
@Setter
@NoArgsConstructor
public class FournisseurComparaisonIA {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "id_demande_achat", nullable = false)
    private Integer demandeAchatId;

    @Column(name = "criteres_selectionnes", nullable = false, columnDefinition = "text")
    private String criteresSelectionnes;

    @Column(name = "resultat_json", nullable = false, columnDefinition = "text")
    private String resultatJson;

    @Column(nullable = false, length = 100)
    private String modele;

    @CreationTimestamp
    @Column(name = "date_analyse", nullable = false)
    private LocalDateTime dateAnalyse;
}
