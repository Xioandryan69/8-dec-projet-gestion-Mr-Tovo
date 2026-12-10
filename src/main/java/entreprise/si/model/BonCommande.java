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
import jakarta.persistence.OneToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "bons_commande")
@Getter
@Setter
@NoArgsConstructor
public class BonCommande {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_demande_achat", nullable = false, columnDefinition = "BIGINT")
    private DemandeAchat demandeAchat;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_fournisseur_reponse", columnDefinition = "BIGINT", unique = true)
    private FournisseurReponse fournisseurReponse;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_fournisseur", nullable = false, columnDefinition = "BIGINT")
    private Fournisseur fournisseur;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_departement", columnDefinition = "BIGINT")
    private Departement departement;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "utilisateur_id", columnDefinition = "BIGINT")
    private Utilisateur utilisateur;

    @Column(name = "date_commande", nullable = false)
    private LocalDate dateCommande = LocalDate.now();

    @Column(name = "date_arriver")
    private LocalDate dateArriver;

    @Column(name = "montant_total", nullable = false, precision = 15, scale = 2)
    private BigDecimal montantTotal = BigDecimal.ZERO;

    @Column(nullable = false, length = 30)
    private String statut = "BROUILLON";

    @Column(columnDefinition = "text")
    private String observation;

    @OneToMany(mappedBy = "bonCommande", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DetailBonCommande> details = new ArrayList<>();
}
