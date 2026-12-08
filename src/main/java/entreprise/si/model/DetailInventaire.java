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
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "details_inventaire", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"id_inventaire", "id_produit"})
})
@Getter
@Setter
@NoArgsConstructor
public class DetailInventaire {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_inventaire", nullable = false)
    private Inventaire inventaire;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_produit", nullable = false)
    private Produit produit;

    @Column(name = "quantite_theorique", nullable = false)
    private Integer quantiteTheorique = 0;

    @Column(name = "quantite_physique", nullable = false)
    private Integer quantitePhysique = 0;

    @Column(insertable = false, updatable = false)
    private Integer ecart;
}
