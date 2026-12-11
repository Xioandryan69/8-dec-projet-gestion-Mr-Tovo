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
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "fournisseur_demandes")
@Getter
@Setter
@NoArgsConstructor
public class FournisseurDemande {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, unique = true, length = 100)
    private String reference;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_demande_achat", nullable = false)
    private DemandeAchat demandeAchat;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_fournisseur", nullable = false)
    private Fournisseur fournisseur;

    @Column(name = "path_document", length = 255)
    private String pathDocument;

    @Column(nullable = false, length = 30)
    private String statut = "A_ENVOYER";

    @Column(name = "date_envoi")
    private LocalDateTime dateEnvoi;

    @OneToMany(mappedBy = "fournisseurDemande", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DetailFournisseurDemande> lignes = new ArrayList<>();

    @OneToOne(mappedBy = "fournisseurDemande", fetch = FetchType.LAZY)
    private FournisseurReponse reponse;
}
