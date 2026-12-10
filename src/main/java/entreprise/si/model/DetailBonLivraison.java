package entreprise.si.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "details_bon_livraison")
@Getter
@Setter
@NoArgsConstructor
public class DetailBonLivraison {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_bon_livraison", nullable = false, columnDefinition = "BIGINT")
    private BonLivraison bonLivraison;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_detail_bon_commande", nullable = false, columnDefinition = "BIGINT")
    private DetailBonCommande detailBonCommande;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_produit", nullable = false, columnDefinition = "BIGINT")
    private Produit produit;

    @Column(name = "quantite_livree", nullable = false, precision = 15, scale = 2)
    private BigDecimal quantiteLivree;
}
