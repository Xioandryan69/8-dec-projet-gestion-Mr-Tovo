package entreprise.si.model;

import jakarta.persistence.Column;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "details_fournisseur_reponse", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"id_fournisseur_reponse", "id_detail_demande_achat"})
})
@Getter
@Setter
@NoArgsConstructor
public class DetailFournisseurReponse {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_fournisseur_reponse", nullable = false)
    private FournisseurReponse fournisseurReponse;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_detail_demande_achat", nullable = false)
    private LigneDemande ligneDemande;

    @Column(nullable = false, length = 30)
    private String statut = "PROPOSE";

    @OneToMany(mappedBy = "detailFournisseurReponse", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<FournisseurReponseCritere> criteres = new ArrayList<>();
}
