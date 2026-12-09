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
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import jakarta.persistence.OneToMany;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.Set;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "details_demande_achat", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"id_demande_achat", "id_produit"})
})
@Getter
@Setter
@NoArgsConstructor
public class LigneDemande {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_demande_achat", nullable = false)
    private DemandeAchat demandeAchat;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_produit", nullable = false)
    private Produit produit;

    @Column(name = "quantite", nullable = false)
    private Integer quantiteDemandee;

    @Transient
    private BigDecimal prixEstime;

    @Transient
    private Fournisseur fournisseurRetenu;

    @OneToMany(mappedBy = "ligneDemande", cascade = CascadeType.ALL,
            orphanRemoval = true)
    private Set<DemandeAchatCritere> criteres = new LinkedHashSet<>();

    public void ajouterCritere(DemandeAchatCritere demandeAchatCritere) {
        demandeAchatCritere.setLigneDemande(this);
        criteres.add(demandeAchatCritere);
    }
}
