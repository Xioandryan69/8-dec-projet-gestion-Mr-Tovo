package entreprise.si.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "bons_reception")
@Getter
@Setter
@NoArgsConstructor
public class BonReception {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_bon_livraison", nullable = false, columnDefinition = "BIGINT")
    private BonLivraison bonLivraison;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_fournisseur", columnDefinition = "BIGINT")
    private Fournisseur fournisseur;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "utilisateur_id", columnDefinition = "BIGINT")
    private Utilisateur utilisateur;

    @Column(name = "date_arrive", nullable = false)
    private LocalDate dateArrive = LocalDate.now();

    @Column(name = "motif_general", columnDefinition = "text")
    private String motifGeneral;

    @Column(nullable = false, length = 30)
    private String statut = "BROUILLON";

    @OneToMany(mappedBy = "bonReception", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DetailBonReception> details = new ArrayList<>();
}
