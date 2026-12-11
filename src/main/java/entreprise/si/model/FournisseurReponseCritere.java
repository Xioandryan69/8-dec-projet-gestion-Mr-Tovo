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
@Table(name = "fournisseur_reponse_criteres", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"id_detail_fournisseur_reponse", "id_critere"})
})
@Getter
@Setter
@NoArgsConstructor
public class FournisseurReponseCritere {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_detail_fournisseur_reponse", nullable = false)
    private DetailFournisseurReponse detailFournisseurReponse;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_critere", nullable = false)
    private Critere critere;

    @Column(nullable = false, length = 255)
    private String valeur;
}
