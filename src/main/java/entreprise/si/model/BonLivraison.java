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
@Table(name = "bons_livraison")
@Getter
@Setter
@NoArgsConstructor
public class BonLivraison {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String reference;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_bon_commande", nullable = false, columnDefinition = "BIGINT")
    private BonCommande bonCommande;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "utilisateur_id", columnDefinition = "BIGINT")
    private Utilisateur utilisateur;

    @Column(name = "date_livraison", nullable = false)
    private LocalDate dateLivraison = LocalDate.now();

    @Column(nullable = false, length = 30)
    private String statut = "BROUILLON";

    @Column(columnDefinition = "text")
    private String observation;

    @OneToMany(mappedBy = "bonLivraison", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DetailBonLivraison> details = new ArrayList<>();

    @OneToMany(mappedBy = "bonLivraison")
    private List<BonRetour> retours = new ArrayList<>();

    @OneToMany(mappedBy = "bonLivraison")
    private List<BonReception> receptions = new ArrayList<>();
}
