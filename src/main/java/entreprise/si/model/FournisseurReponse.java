package entreprise.si.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "fournisseur_reponses")
@Getter
@Setter
@NoArgsConstructor
public class FournisseurReponse {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_fournisseur_demande", nullable = false, unique = true, columnDefinition = "BIGINT")
    private FournisseurDemande fournisseurDemande;

    @CreationTimestamp
    @Column(name = "date_reponse", nullable = false)
    private LocalDateTime dateReponse;

    @Column(nullable = false, length = 20)
    private String statut = "RECUE";

    @Column(name = "path_document", length = 500)
    private String pathDocument;

    @Column(name = "date_validite")
    private LocalDate dateValidite;

    @Column(name = "montant_total", nullable = false, precision = 15, scale = 2)
    private BigDecimal montantTotal = BigDecimal.ZERO;

    @OneToMany(mappedBy = "fournisseurReponse", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DetailFournisseurReponse> lignes = new ArrayList<>();
}
