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
import jakarta.persistence.Transient;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "demandes_achat")
@Getter
@Setter
@NoArgsConstructor
public class DemandeAchat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Transient
    private String reference;

    @CreationTimestamp
    @Column(name = "date_demande", nullable = false)
    private LocalDateTime dateDemande;

    @Column(nullable = false, columnDefinition = "text")
    private String motif;

    @Column(nullable = false, length = 30)
    private String statut = "BROUILLON";

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_departement", nullable = false)
    private Departement departement;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "utilisateur_id", nullable = false)
    private Utilisateur utilisateur;

    @OneToMany(mappedBy = "demandeAchat", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<LigneDemande> lignes = new ArrayList<>();

    public void ajouterLigne(LigneDemande ligne) {
        ligne.setDemandeAchat(this);
        lignes.add(ligne);
    }

    public void retirerLigne(LigneDemande ligne) {
        lignes.remove(ligne);
        ligne.setDemandeAchat(null);
    }

    @PostLoad
    @PostPersist
    private void genererReference() {
        if (id != null) {
            reference = "DA-" + String.format(Locale.ROOT, "%010d", id);
        }
    }
}
