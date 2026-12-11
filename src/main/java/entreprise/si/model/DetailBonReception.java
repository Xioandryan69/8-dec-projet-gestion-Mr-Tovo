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
@Table(name = "details_bon_reception")
@Getter
@Setter
@NoArgsConstructor
public class DetailBonReception {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_bon_reception", nullable = false, columnDefinition = "BIGINT")
    private BonReception bonReception;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_produit", nullable = false, columnDefinition = "BIGINT")
    private Produit produit;

    @Column(name = "quantite_recu", nullable = false, precision = 15, scale = 2)
    private BigDecimal quantiteRecu;

    @Column(name = "motif_detail", columnDefinition = "text")
    private String motifDetail;
}
