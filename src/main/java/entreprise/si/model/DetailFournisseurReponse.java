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
import java.math.BigDecimal;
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
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_fournisseur_reponse", nullable = false)
    private FournisseurReponse fournisseurReponse;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_detail_demande_achat", nullable = false, columnDefinition = "BIGINT")
    private LigneDemande ligneDemande;

    @Column(nullable = false, length = 20)
    private String statut = "PROPOSE";

    @Column(name = "quantite_proposee", nullable = false, precision = 15, scale = 2)
    private BigDecimal quantiteProposee = BigDecimal.ZERO;

    @Column(name = "prix_unitaire", nullable = false, precision = 15, scale = 2)
    private BigDecimal prixUnitaire = BigDecimal.ZERO;

    @Column(name = "delai_livraison_jours")
    private Integer delaiLivraisonJours;

    @Column(name = "montant_ligne", precision = 15, scale = 2, insertable = false, updatable = false)
    private BigDecimal montantLigne;

    @Column(name = "prix_livraison", precision = 15, scale = 2)
    private BigDecimal prixLivraison = BigDecimal.ZERO;

    @OneToMany(mappedBy = "detailFournisseurReponse", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<FournisseurReponseCritere> criteres = new ArrayList<>();
}
