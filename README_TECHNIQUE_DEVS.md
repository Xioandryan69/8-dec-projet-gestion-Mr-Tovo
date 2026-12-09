# Spécifications Techniques & Répartition Détaillée (5 Développeurs)

Ce document précise pour chaque développeur :

1. **Les fichiers exacts** à créer ou modifier (`Model`, `Repository`, `Service`, `Controller`, `Templates`, `SQL`).
2. **Les signatures de méthodes exactes** (notamment les méthodes d'interface appelées entre modules).
3. **La logique métier attendue** (règles de calcul, transitions de statuts, validations, gestion des erreurs et transactions).

---

## Conventions & Règles Communes à Tous les Développeurs

* **Configuration JPA** :
  * `spring.jpa.hibernate.ddl-auto=validate` $\rightarrow$ Toute entité JPA doit correspondre **au caractère près** aux tables/colonnes PostgreSQL de `table.sql`.
  * `spring.jpa.open-in-view=false` $\rightarrow$ Toute relation affichée dans Thymeleaf doit être chargée via `JOIN FETCH` ou `@EntityGraph` dans le `Repository`.
* **Transactions** : Toute méthode de service modifiant plusieurs tables ou mettant à jour des stocks/statuts doit être annotée `@Transactional`.
* **Rôles Spring Security** : `ADMIN`, `RH`, `MANAGER`, `GESTIONNAIRE_STOCK`, `ACHETEUR`, `COMPTABLE`.
* **Contrats d'intégration inter-modules** : Ne jamais modifier la signature d'une méthode marquée `[INTER-MODULE]` sans prévenir le développeur consommateur.

---

## DEV 1 — Module 3 : Automatisations Stock & Alertes

### 1. Fichiers concernés

* **Repositories** :
  * `src/main/java/entreprise/si/repository/StockRepository.java` (Modifier)
  * `src/main/java/entreprise/si/repository/MouvementRepository.java` (Modifier)
* **Services** :
  * `src/main/java/entreprise/si/service/StockService.java` (Modifier)
  * `src/main/java/entreprise/si/service/MouvementService.java` (Modifier)
* **Controllers & Vues** :
  * `src/main/java/entreprise/si/controller/StockController.java` (Modifier)
  * `src/main/java/entreprise/si/controller/MouvementController.java` (Modifier)
  * `src/main/resources/templates/stocks/list.html` (Modifier — ajout badge/bandeau alerte)

---

### 2. Signatures de méthodes attendues

#### `StockRepository.java`

```java
@Query("SELECT s FROM Stock s JOIN FETCH s.produit JOIN FETCH s.departement WHERE s.quantite <= s.stockMinimum")
List<Stock> findStocksEnAlerte();

@Query("SELECT s FROM Stock s JOIN FETCH s.produit JOIN FETCH s.departement WHERE s.departement.id = :departementId AND s.produit.id = :produitId")
Optional<Stock> findByDepartementIdAndProduitId(@Param("departementId") Integer departementId, @Param("produitId") Integer produitId);
```

#### `StockService.java`

```java
public List<Stock> getStocksEnAlerte();

@Transactional
public Stock crediterStock(Integer departementId, Integer produitId, Integer quantite, String motif, Utilisateur auteur);

@Transactional
public Stock debiterStock(Integer departementId, Integer produitId, Integer quantite, String motif, Utilisateur auteur);
```

#### `MouvementService.java` (Contrats `[INTER-MODULE]`)

```java
@Transactional
public Mouvement validerMouvement(Integer mouvementId, Utilisateur validateur);

/**
 * [INTER-MODULE] Appelé par Dev 2 (BesoinService) lors du passage d'un besoin à VALIDE_STOCK.
 */
@Transactional
public Mouvement creerEtValiderSortieDepuisBesoin(Besoin besoin, Utilisateur gestionnaireStock);

/**
 * [INTER-MODULE] Appelé par Dev 5 (BonReceptionService) lors de la validation d'une réception CONFORME.
 */
@Transactional
public Mouvement creerEtValiderEntreeDepuisReception(BonReception bonReception, Utilisateur gestionnaireStock);
```

---

### 3. Logique métier détaillée

1. **`debiterStock(...)`** :
   * Vérifier que `quantite > 0`.
   * Récupérer le `Stock` pour `(departementId, produitId)` ; lever une exception métier si inexistant.
   * Vérifier que `stock.getQuantite() >= quantite` (interdire tout stock négatif).
   * Sauvegarder `ancienneQuantite = stock.getQuantite()`.
   * Mettre à jour `nouvelleQuantite = ancienneQuantite - quantite`, enregistrer le `Stock`.
   * Insérer un enregistrement dans `Historique` (`stock`, `ancienneQuantite`, `nouvelleQuantite`, `dateModification = LocalDateTime.now()`, `utilisateur = auteur`, `motif`).
2. **`crediterStock(...)`** :
   * Vérifier que `quantite > 0`.
   * Si le couple `(departementId, produitId)` n'existe pas encore dans `stocks`, créer une nouvelle ligne `Stock` avec `quantite = 0` et `stockMinimum = 0`.
   * Calculer `nouvelleQuantite = ancienneQuantite + quantite`, sauvegarder `Stock` et créer l'entrée `Historique`.
3. **`validerMouvement(mouvementId, validateur)`** :
   * Vérifier que le mouvement n'est pas déjà `VALIDE` (idempotence).
   * Parcourir ses `DetailMouvement` :
     * Si `typeMouvement == "ENTREE"` $\rightarrow$ appeler `crediterStock(...)`.
     * Si `typeMouvement == "SORTIE"` $\rightarrow$ appeler `debiterStock(...)`.
   * Passer `mouvement.statut = "VALIDE"`.
4. **Alertes de stock minimum** :
   * Injecter `stocksEnAlerte` dans le `Model` sur `GET /stocks` (et sur le dashboard si applicable).
   * Afficher un bandeau d'alerte en haut de `stocks/list.html` si `!stocksEnAlerte.isEmpty()` et surligner les lignes où `quantite <= stockMinimum`.

---

## DEV 2 — Module 4 : Expressions de Besoins

### 1. Fichiers concernés

* **SQL** : `sql/table.sql` (Ajouter `besoins` et `details_besoin`)
* **Models** :
  * `src/main/java/entreprise/si/model/Besoin.java` (Créer)
  * `src/main/java/entreprise/si/model/DetailBesoin.java` (Créer)
* **Repositories** :
  * `src/main/java/entreprise/si/repository/BesoinRepository.java` (Créer)
  * `src/main/java/entreprise/si/repository/DetailBesoinRepository.java` (Créer)
* **Services** :
  * `src/main/java/entreprise/si/service/BesoinService.java` (Créer)
* **Controllers & Vues** :
  * `src/main/java/entreprise/si/controller/BesoinController.java` (Créer)
  * `src/main/resources/templates/besoins/list.html` (Créer)
  * `src/main/resources/templates/besoins/form.html` (Créer)
  * `src/main/resources/templates/besoins/detail.html` (Créer)

---

### 2. Statuts normalisés de `Besoin`

* `EN_ATTENTE_MANAGER` : créé par un employé/demandeur, en attente de validation du `MANAGER`.
* `REJETE_MANAGER` : refusé par le `MANAGER`.
* `VALIDE_MANAGER` : approuvé par le `MANAGER`, transmis au `GESTIONNAIRE_STOCK`.
* `VALIDE_STOCK` : stock disponible $\rightarrow$ mouvement de sortie déclenché chez Dev 1.
* `A_ACHETER` : stock insuffisant $\rightarrow$ prêt à être consolidé dans une `DemandeAchat` chez Dev 4.

---

### 3. Signatures de méthodes attendues

#### `BesoinRepository.java`

```java
@Query("SELECT DISTINCT b FROM Besoin b LEFT JOIN FETCH b.departement LEFT JOIN FETCH b.demandeur ORDER BY b.dateCreation DESC")
List<Besoin> findAllWithRelations();

@Query("SELECT b FROM Besoin b LEFT JOIN FETCH b.departement LEFT JOIN FETCH b.demandeur LEFT JOIN FETCH b.details d LEFT JOIN FETCH d.produit WHERE b.id = :id")
Optional<Besoin> findByIdWithDetails(@Param("id") Integer id);

/**
 * [INTER-MODULE] Utilisé par Dev 4 (DemandeAchatService) pour lister les besoins à approvisionner.
 */
@Query("SELECT DISTINCT b FROM Besoin b LEFT JOIN FETCH b.departement LEFT JOIN FETCH b.details d LEFT JOIN FETCH d.produit WHERE b.statut = 'A_ACHETER'")
List<Besoin> findBesoinsAAcheter();
```

#### `BesoinService.java`

```java
public List<Besoin> findAll();
public Besoin findByIdWithDetails(Integer id);

@Transactional
public Besoin creerBesoin(Besoin besoin, List<Integer> produitIds, List<Integer> quantites, Utilisateur demandeur);

@Transactional
public Besoin validerParManager(Integer besoinId, Utilisateur manager);

@Transactional
public Besoin rejeterParManager(Integer besoinId, String motifRejet, Utilisateur manager);

@Transactional
public Besoin traiterParStock(Integer besoinId, Utilisateur gestionnaireStock);
```

#### `BesoinController.java`

```java
@GetMapping
public String list(Model model);

@GetMapping("/new")
public String createForm(Model model);

@PostMapping
public String save(@ModelAttribute Besoin besoin,
                   @RequestParam("produitIds") List<Integer> produitIds,
                   @RequestParam("quantites") List<Integer> quantites,
                   Principal principal);

@GetMapping("/{id}")
public String detail(@PathVariable Integer id, Model model);

@PostMapping("/{id}/valider-manager")
public String validerManager(@PathVariable Integer id, Principal principal);

@PostMapping("/{id}/rejeter-manager")
public String rejeterManager(@PathVariable Integer id, @RequestParam("motif") String motif, Principal principal);

@PostMapping("/{id}/traiter-stock")
public String traiterStock(@PathVariable Integer id, Principal principal);
```

---

### 4. Logique métier détaillée

1. **`creerBesoin(...)`** :
   * Générer une référence unique (ex: `BES-2026-0001`).
   * Associer le département du demandeur, `statut = "EN_ATTENTE_MANAGER"`, `dateCreation = LocalDateTime.now()`.
   * Filtrer les lignes où `produitId != null && quantite > 0`. Refuser la sauvegarde si aucune ligne valide.
2. **`validerParManager(besoinId, manager)`** :
   * Vérifier que `besoin.statut.equals("EN_ATTENTE_MANAGER")`.
   * Vérifier que le manager appartient au même département (sauf rôle `ADMIN`).
   * Passer `statut = "VALIDE_MANAGER"`.
3. **`traiterParStock(besoinId, gestionnaireStock)`** :
   * Vérifier que `besoin.statut.equals("VALIDE_MANAGER")`.
   * Pour chaque `DetailBesoin`, consulter le `Stock` du département concerné via `stockService.findByDepartementIdAndProduitId(...)`.
   * **Cas A — Tout est disponible** (`stock.quantite >= detail.quantiteDemandee` pour toutes les lignes) :
     * Fixer `detail.quantiteAccordee = detail.quantiteDemandee`.
     * Passer `besoin.statut = "VALIDE_STOCK"`.
     * Appeler `mouvementService.creerEtValiderSortieDepuisBesoin(besoin, gestionnaireStock)` (Dev 1).
   * **Cas B — Stock insuffisant sur au moins une ligne** :
     * Passer `besoin.statut = "A_ACHETER"` afin que le module Achats (Dev 4) puisse le prendre en charge.

---

## DEV 3 — Module 5 & Module 6 (Comparatif) : Fournisseurs & Aide à la Décision

### 1. Fichiers concernés

* **SQL** : `sql/table.sql` (Ajouter `fournisseurs`, `fournisseur_produits`)
* **Models** :
  * `src/main/java/entreprise/si/model/Fournisseur.java` (Créer)
  * `src/main/java/entreprise/si/model/FournisseurProduit.java` (Créer)
* **Repositories** :
  * `src/main/java/entreprise/si/repository/FournisseurRepository.java` (Créer)
  * `src/main/java/entreprise/si/repository/FournisseurProduitRepository.java` (Créer)
* **Services & DTOs** :
  * `src/main/java/entreprise/si/service/FournisseurService.java` (Créer)
  * `src/main/java/entreprise/si/service/ComparatifService.java` (Créer)
  * `src/main/java/entreprise/si/dto/OffreComparatifDTO.java` (Créer)
* **Controllers & Vues** :
  * `src/main/java/entreprise/si/controller/FournisseurController.java` (Créer)
  * `src/main/resources/templates/fournisseurs/list.html` (Créer)
  * `src/main/resources/templates/fournisseurs/form.html` (Créer)
  * `src/main/resources/templates/fournisseurs/catalogue.html` (Créer)
  * `src/main/resources/templates/proformas/comparatif.html` (Créer — appelé par `ProformaController` ou contrôleur dédié)

---

### 2. Signatures de méthodes attendues

#### `FournisseurService.java`

```java
public List<Fournisseur> findAllWithVille();
public Fournisseur findById(Integer id);

@Transactional
public Fournisseur save(Fournisseur fournisseur);

@Transactional
public void deleteById(Integer id);

public List<FournisseurProduit> getCatalogueByFournisseur(Integer fournisseurId);

@Transactional
public FournisseurProduit ajouterOuModifierPrixProduit(Integer fournisseurId, Integer produitId, BigDecimal prixUnitaire);
```

#### `ComparatifService.java` (Contrat `[INTER-MODULE]` avec Dev 4)

```java
/**
 * Évalue toutes les proformas reçues pour une demande d'achat donnée
 * et retourne la liste classée de la meilleure offre à la moins bonne.
 */
public List<OffreComparatifDTO> comparerProformas(Integer demandeAchatId);
```

#### `OffreComparatifDTO.java`

```java
public class OffreComparatifDTO {
    private Proforma proforma;
    private Fournisseur fournisseur;
    private BigDecimal montantTotal;       // Critère Mora (prix)
    private Double distanceKm;             // Critère Akaiky (proximité)
    private Integer delaiLivraisonJours;   // Critère rapidité
    private Double scoreGlobal;            // Score pondéré sur 100
    private boolean meilleurPrix;          // Badge "Mora"
    private boolean plusProche;            // Badge "Akaiky"
    private boolean recommande;            // Meilleur score global
}
```

---

### 3. Logique métier détaillée

1. **Critères *Mora* et *Akaiky* sur le référentiel Fournisseurs** :
   * `Fournisseur` porte une relation `@ManyToOne` vers `Ville` (table existante `villes`), un champ `distanceKm` (`Double`), `delaiMoyenJours` (`Integer`), `conditionsPaiement` (`String`).
   * `FournisseurProduit` associe `(fournisseur_id, produit_id)` à un `prixUnitaire` (`BigDecimal`) pour pré-remplir ou référencer les prix catalogue (*Mora*).
2. **Algorithme de scoring dans `ComparatifService.comparerProformas(demandeAchatId)`** :
   * Charger toutes les `Proforma` de la `DemandeAchat` ayant le statut `"RECUE"` via `ProformaRepository` (Dev 4).
   * Calculer pour chaque proforma :
     * `montantTotal = sum(detail.quantite * detail.prixUnitaire)`.
     * `distanceKm = fournisseur.getDistanceKm() != null ? fournisseur.getDistanceKm() : 999.0`.
     * `delaiLivraisonJours = proforma.getDelaiLivraisonJours() != null ? proforma.getDelaiLivraisonJours() : 30`.
   * Normaliser chaque critère entre `0` et `1` par rapport au minimum et maximum des offres concurrentes :
     * $\text{ScorePrix} = \frac{\text{MinPrix}}{\text{PrixOffre}}$ (poids **50%** — *Mora*)
     * $\text{ScoreDistance} = \frac{\text{MinDistance}}{\text{DistanceOffre}}$ (poids **30%** — *Akaiky*)
     * $\text{ScoreDelai} = \frac{\text{MinDelai}}{\text{DelaiOffre}}$ (poids **20%**)
     * $\text{ScoreGlobal} = (0.5 \times \text{ScorePrix} + 0.3 \times \text{ScoreDistance} + 0.2 \times \text{ScoreDelai}) \times 100$.
   * Trier par `scoreGlobal` décroissant, marquer `meilleurPrix = true` sur le coût le plus bas, `plusProche = true` sur la distance la plus faible et `recommande = true` sur le 1er du classement.
3. **Vue `proformas/comparatif.html`** :
   * Afficher le tableau comparatif avec les badges visuels (`Mora`, `Akaiky`, `Recommandé`) et un formulaire `POST /bons-commande/generer/{proformaId}` pointant vers le contrôleur de Dev 4.

---

## DEV 4 — Module 6 : Achats, Proformas (SMTP) & Bons de Commande

### 1. Fichiers concernés

* **SQL** : `sql/table.sql` (Ajouter `demandes_achat`, `details_demande_achat`, `proformas`, `details_proforma`, `bons_commande`, `details_bon_commande`)
* **Models** :
  * `DemandeAchat.java`, `DetailDemandeAchat.java` (Créer)
  * `Proforma.java`, `DetailProforma.java` (Créer)
  * `BonCommande.java`, `DetailBonCommande.java` (Créer)
* **Repositories** :
  * `DemandeAchatRepository.java`, `ProformaRepository.java`, `BonCommandeRepository.java` (Créer)
* **Services** :
  * `EmailService.java` (Créer — partagé avec Dev 5)
  * `DemandeAchatService.java` (Créer)
  * `ProformaService.java` (Créer)
  * `BonCommandeService.java` (Créer)
* **Controllers & Vues** :
  * `DemandeAchatController.java` + `templates/demandes-achat/list.html`, `form.html`
  * `ProformaController.java` + `templates/proformas/list.html`, `form.html`
  * `BonCommandeController.java` + `templates/bons-commande/list.html`, `detail.html`

---

### 2. Statuts normalisés

* **`DemandeAchat`** : `BROUILLON` $\rightarrow$ `EN_CONSULTATION` $\rightarrow$ `COMMANDEE`
* **`Proforma`** : `ENVOYEE` (mail envoyé au fournisseur) $\rightarrow$ `RECUE` (prix saisis) $\rightarrow$ `RETENUE` / `REJETEE`
* **`BonCommande`** : `EMIS` $\rightarrow$ `ENVOYE` $\rightarrow$ `RECEPTIONNE_PARTIEL` / `LIVRE`

---

### 3. Signatures de méthodes attendues

#### `EmailService.java` (Contrat `[INTER-MODULE]` avec Dev 5)

```java
@Async
public void envoyerEmailSimple(String destinataire, String sujet, String contenuTexte);

@Async
public void envoyerDemandeProforma(Proforma proforma);

@Async
public void envoyerBonCommande(BonCommande bonCommande);
```

#### `DemandeAchatService.java`

```java
@Transactional
public DemandeAchat creerDepuisBesoins(List<Integer> besoinIds, Utilisateur acheteur);

public List<DemandeAchat> findAll();
public DemandeAchat findByIdWithDetails(Integer id);
```

#### `ProformaService.java`

```java
@Transactional
public List<Proforma> lancerConsultationFournisseurs(Integer demandeAchatId, List<Integer> fournisseurIds);

@Transactional
public Proforma enregistrerReponseFournisseur(Integer proformaId, Integer delaiLivraisonJours, Map<Integer, BigDecimal> prixParProduitId);

/**
 * [INTER-MODULE] Utilisé par Dev 3 (ComparatifService).
 */
public List<Proforma> findRecuesByDemandeAchatId(Integer demandeAchatId);
```

#### `BonCommandeService.java`

```java
@Transactional
public BonCommande genererDepuisProforma(Integer proformaId, Utilisateur acheteur);

public BonCommande findByIdWithDetails(Integer id);
public List<BonCommande> findAll();
```

---

### 4. Logique métier détaillée

1. **Consolidation des besoins (`creerDepuisBesoins`)** :
   * Récupérer les `Besoin` sélectionnés (statut `A_ACHETER`).
   * Regrouper leurs `DetailBesoin` par `produit_id` en additionnant les quantités demandées pour générer les `DetailDemandeAchat`.
   * Générer une référence `DA-2026-XXXX` et sauvegarder la `DemandeAchat`.
2. **Envoi des demandes de Proforma (`lancerConsultationFournisseurs`)** :
   * Pour chaque `fournisseurId` sélectionné, créer une `Proforma` (`statut = "ENVOYEE"`) contenant les lignes produits de la `DemandeAchat` (sans prix).
   * Appeler `emailService.envoyerDemandeProforma(proforma)` pour envoyer le mail SMTP de demande de devis au fournisseur.
   * Passer `demandeAchat.statut = "EN_CONSULTATION"`.
3. **Saisie de la réponse fournisseur (`enregistrerReponseFournisseur`)** :
   * Mettre à jour chaque `DetailProforma.prixUnitaire` et `proforma.delaiLivraisonJours`.
   * Calculer `proforma.montantTotal` et passer `proforma.statut = "RECUE"`.
4. **Génération du Bon de Commande (`genererDepuisProforma`)** :
   * Déclenché depuis `/proformas/comparatif` (Dev 3) via `POST /bons-commande/generer/{proformaId}`.
   * Passer la proforma gagnante à `RETENUE` et toutes les autres proformas de la même `DemandeAchat` à `REJETEE`.
   * Créer le `BonCommande` (`BC-2026-XXXX`, `statut = "EMIS"`) en copiant les lignes, quantités et prix unitaires de la proforma retenue.
   * Passer `demandeAchat.statut = "COMMANDEE"`.

---

## DEV 5 — Module 7 : Réception, Litiges (PBM) & Facturation (Contrôle 3 Voies)

### 1. Fichiers concernés

* **SQL** : `sql/table.sql` (Ajouter `bons_reception`, `details_bon_reception`, `bons_retour`, `details_bon_retour`, `factures`, `details_facture`)
* **Models** :
  * `BonReception.java`, `DetailBonReception.java` (Créer)
  * `BonRetour.java`, `DetailBonRetour.java` (Créer)
  * `Facture.java`, `DetailFacture.java` (Créer)
* **Repositories** :
  * `BonReceptionRepository.java`, `BonRetourRepository.java`, `FactureRepository.java` (Créer)
* **Services** :
  * `BonReceptionService.java` (Créer)
  * `BonRetourService.java` (Créer)
  * `FactureService.java` (Créer)
* **Controllers & Vues** :
  * `BonReceptionController.java` + `templates/bons-reception/list.html`, `form.html`
  * `BonRetourController.java` + `templates/bons-retour/list.html`, `form.html`
  * `FactureController.java` + `templates/factures/list.html`, `form.html`

---

### 2. Statuts normalisés

* **`BonReception`** : `CONFORME` (livraison 100% conforme au BC) ou `PBM` (écart quantité ou produit défectueux).
* **`BonRetour`** : `EMIS` $\rightarrow$ `ENVOYE_FOURNISSEUR` $\rightarrow$ `CLOTURE` (avoir ou remplacement reçu).
* **`Facture`** : `EN_ATTENTE_CONTROLE` $\rightarrow$ `VALIDEE` (contrôle 3 voies OK) ou `LITIGE` (écart détecté) $\rightarrow$ `PAYEE`.

---

### 3. Signatures de méthodes attendues

#### `BonReceptionService.java`

```java
@Transactional
public BonReception enregistrerReception(Integer bonCommandeId,
                                         Integer departementId,
                                         String numeroBlFournisseur,
                                         Map<Integer, Integer> quantitesRecuesParProduitId,
                                         Map<Integer, String> observationsParProduitId,
                                         Utilisateur receptionnaire);
```

#### `BonRetourService.java`

```java
@Transactional
public BonRetour creerBonRetourDepuisReception(Integer bonReceptionId, String motifGeneral, Utilisateur auteur);
```

#### `FactureService.java`

```java
@Transactional
public Facture enregistrerEtControlerFacture(Facture facture, List<DetailFacture> lignesFacture);

public boolean verifierControleTroisVoies(Facture facture);

@Transactional
public Facture marquerCommePayee(Integer factureId, Utilisateur comptable);

public List<Facture> rechercherFactures(Integer fournisseurId, String statut, LocalDate echeanceMax);
```

---

### 4. Logique métier détaillée

1. **Contrôle à la réception (`enregistrerReception`)** :
   * Charger le `BonCommande` et comparer pour chaque produit `quantiteCommandee` vs `quantiteRecue`.
   * Créer `BonReception` (`BR-2026-XXXX`) et ses `DetailBonReception`.
   * **Si toutes les lignes ont `quantiteRecue == quantiteCommandee` et aucune anomalie** :
     * `bonReception.statut = "CONFORME"`.
     * `bonCommande.statut = "LIVRE"`.
     * Appeler `mouvementService.creerEtValiderEntreeDepuisReception(bonReception, receptionnaire)` (Dev 1) pour incrémenter le stock.
   * **Si au moins une ligne a `quantiteRecue < quantiteCommandee` ou un défaut signalé** :
     * `bonReception.statut = "PBM"`.
     * Si une partie des produits est saine et reçue, créditer le stock uniquement pour les quantités conformes reçues, puis rediriger vers la création d'un `BonRetour` (`PBM`).
2. **Gestion des litiges `PBM` (`creerBonRetourDepuisReception`)** :
   * Créer `BonRetour` (`RET-2026-XXXX`) pour les quantités manquantes ou défectueuses (`quantiteManquante = quantiteCommandee - quantiteRecue`).
   * Appeler `emailService.envoyerEmailSimple(...)` (Dev 4) pour notifier automatiquement le fournisseur de la non-conformité / demande d'avoir.
3. **Contrôle 3 voies comptable (`verifierControleTroisVoies`)** :
   * Comparer les 3 documents liés au même `BonCommande` :
     1. **Bon de Commande (`BC`)** : prix unitaires négociés et quantités commandées.
     2. **Bon(s) de Réception (`BR`)** : quantités effectivement acceptées en stock (déduction faite des `BonRetour` non remplacés).
     3. **Facture Fournisseur (`Facture`)** : quantités facturées et prix unitaires facturés.
   * **Règle de validation** :
     * Pour chaque produit de la facture : `qteFacturee <= qteAccepteeEnReception` **ET** `prixUnitaireFacture.compareTo(prixUnitaireBC) == 0`.
     * Si conforme $\rightarrow$ `facture.statut = "VALIDEE"` (prête pour paiement par le `COMPTABLE`).
     * Sinon $\rightarrow$ `facture.statut = "LITIGE"` avec enregistrement du motif de l'écart (ex: *"Quantité facturée supérieure à la quantité réceptionnée"* ou *"Écart de prix unitaire avec le BC"*).

---

## Matrice Récapitulative des Dépendances Inter-Module

Spécifications Techniques & Répartition Détaillée (5 Développeurs)
Ce document précise pour chaque développeur :
Les fichiers exacts à créer ou modifier (Model, Repository, Service, Controller, Templates, SQL).
Les signatures de méthodes exactes (notamment les méthodes d'interface appelées entre modules).
La logique métier attendue (règles de calcul, transitions de statuts, validations, gestion des erreurs et transactions).

Conventions & Règles Communes à Tous les Développeurs
Configuration JPA :
spring.jpa.hibernate.ddl-auto=validate $\rightarrow$ Toute entité JPA doit correspondre au caractère près aux tables/colonnes PostgreSQL de table.sql.
spring.jpa.open-in-view=false $\rightarrow$ Toute relation affichée dans Thymeleaf doit être chargée via JOIN FETCH ou @EntityGraph dans le Repository.
Transactions : Toute méthode de service modifiant plusieurs tables ou mettant à jour des stocks/statuts doit être annotée @Transactional.
Rôles Spring Security : ADMIN, RH, MANAGER, GESTIONNAIRE_STOCK, ACHETEUR, COMPTABLE.
Contrats d'intégration inter-modules : Ne jamais modifier la signature d'une méthode marquée [INTER-MODULE] sans prévenir le développeur consommateur.

DEV 1 — Module 3 : Automatisations Stock & Alertes

1. Fichiers concernés
   Repositories :
   src/main/java/entreprise/si/repository/StockRepository.java (Modifier)
   src/main/java/entreprise/si/repository/MouvementRepository.java (Modifier)
   Services :
   src/main/java/entreprise/si/service/StockService.java (Modifier)
   src/main/java/entreprise/si/service/MouvementService.java (Modifier)
   Controllers & Vues :
   src/main/java/entreprise/si/controller/StockController.java (Modifier)
   src/main/java/entreprise/si/controller/MouvementController.java (Modifier)
   src/main/resources/templates/stocks/list.html (Modifier — ajout badge/bandeau alerte)
2. Signatures de méthodes attendues
   StockRepository.java
   @Query("SELECT s FROM Stock s JOIN FETCH s.produit JOIN FETCH s.departement WHERE s.quantite <= s.stockMinimum")
   List<Stock></stock> findStocksEnAlerte();

@Query("SELECT s FROM Stock s JOIN FETCH s.produit JOIN FETCH s.departement WHERE s.departement.id = :departementId AND s.produit.id = :produitId")
Optional<Stock></stock> findByDepartementIdAndProduitId(@Param("departementId") Integer departementId, @Param("produitId") Integer produitId);
StockService.java
public List<Stock></stock> getStocksEnAlerte();

@Transactional
public Stock crediterStock(Integer departementId, Integer produitId, Integer quantite, String motif, Utilisateur auteur);

@Transactional
public Stock debiterStock(Integer departementId, Integer produitId, Integer quantite, String motif, Utilisateur auteur);
MouvementService.java (Contrats [INTER-MODULE])
@Transactional
public Mouvement validerMouvement(Integer mouvementId, Utilisateur validateur);

/**

* [INTER-MODULE] Appelé par Dev 2 (BesoinService) lors du passage d'un besoin à VALIDE_STOCK.
  */
  @Transactional
  public Mouvement creerEtValiderSortieDepuisBesoin(Besoin besoin, Utilisateur gestionnaireStock);

/**

* [INTER-MODULE] Appelé par Dev 5 (BonReceptionService) lors de la validation d'une réception CONFORME.
  */
  @Transactional
  public Mouvement creerEtValiderEntreeDepuisReception(BonReception bonReception, Utilisateur gestionnaireStock);

3. Logique métier détaillée
   debiterStock(...) :
   Vérifier que quantite > 0.
   Récupérer le Stock pour (departementId, produitId) ; lever une exception métier si inexistant.
   Vérifier que stock.getQuantite() >= quantite (interdire tout stock négatif).
   Sauvegarder ancienneQuantite = stock.getQuantite().
   Mettre à jour nouvelleQuantite = ancienneQuantite - quantite, enregistrer le Stock.
   Insérer un enregistrement dans Historique (stock, ancienneQuantite, nouvelleQuantite, dateModification = LocalDateTime.now(), utilisateur = auteur, motif).
   crediterStock(...) :
   Vérifier que quantite > 0.
   Si le couple (departementId, produitId) n'existe pas encore dans stocks, créer une nouvelle ligne Stock avec quantite = 0 et stockMinimum = 0.
   Calculer nouvelleQuantite = ancienneQuantite + quantite, sauvegarder Stock et créer l'entrée Historique.
   validerMouvement(mouvementId, validateur) :
   Vérifier que le mouvement n'est pas déjà VALIDE (idempotence).
   Parcourir ses DetailMouvement :
   Si typeMouvement == "ENTREE" $\rightarrow$ appeler crediterStock(...).
   Si typeMouvement == "SORTIE" $\rightarrow$ appeler debiterStock(...).
   Passer mouvement.statut = "VALIDE".
   Alertes de stock minimum :
   Injecter stocksEnAlerte dans le Model sur GET /stocks (et sur le dashboard si applicable).
   Afficher un bandeau d'alerte en haut de stocks/list.html si !stocksEnAlerte.isEmpty() et surligner les lignes où quantite <= stockMinimum.

DEV 2 — Module 4 : Expressions de Besoins

1. Fichiers concernés
   SQL : sql/table.sql (Ajouter besoins et details_besoin)
   Models :
   src/main/java/entreprise/si/model/Besoin.java (Créer)
   src/main/java/entreprise/si/model/DetailBesoin.java (Créer)
   Repositories :
   src/main/java/entreprise/si/repository/BesoinRepository.java (Créer)
   src/main/java/entreprise/si/repository/DetailBesoinRepository.java (Créer)
   Services :
   src/main/java/entreprise/si/service/BesoinService.java (Créer)
   Controllers & Vues :
   src/main/java/entreprise/si/controller/BesoinController.java (Créer)
   src/main/resources/templates/besoins/list.html (Créer)
   src/main/resources/templates/besoins/form.html (Créer)
   src/main/resources/templates/besoins/detail.html (Créer)
2. Statuts normalisés de Besoin
   EN_ATTENTE_MANAGER : créé par un employé/demandeur, en attente de validation du MANAGER.
   REJETE_MANAGER : refusé par le MANAGER.
   VALIDE_MANAGER : approuvé par le MANAGER, transmis au GESTIONNAIRE_STOCK.
   VALIDE_STOCK : stock disponible $\rightarrow$ mouvement de sortie déclenché chez Dev 1.
   A_ACHETER : stock insuffisant $\rightarrow$ prêt à être consolidé dans une DemandeAchat chez Dev 4.
3. Signatures de méthodes attendues
   BesoinRepository.java
   @Query("SELECT DISTINCT b FROM Besoin b LEFT JOIN FETCH b.departement LEFT JOIN FETCH b.demandeur ORDER BY b.dateCreation DESC")
   List<Besoin></besoin> findAllWithRelations();

@Query("SELECT b FROM Besoin b LEFT JOIN FETCH b.departement LEFT JOIN FETCH b.demandeur LEFT JOIN FETCH b.details d LEFT JOIN FETCH d.produit WHERE b.id = :id")
Optional<Besoin></besoin> findByIdWithDetails(@Param("id") Integer id);

/**

* [INTER-MODULE] Utilisé par Dev 4 (DemandeAchatService) pour lister les besoins à approvisionner.
  */
  @Query("SELECT DISTINCT b FROM Besoin b LEFT JOIN FETCH b.departement LEFT JOIN FETCH b.details d LEFT JOIN FETCH d.produit WHERE b.statut = 'A_ACHETER'")
  List<Besoin></besoin> findBesoinsAAcheter();
  BesoinService.java
  public List<Besoin></besoin> findAll();
  public Besoin findByIdWithDetails(Integer id);

@Transactional
public Besoin creerBesoin(Besoin besoin, List<Integer></integer> produitIds, List<Integer></integer> quantites, Utilisateur demandeur);

@Transactional
public Besoin validerParManager(Integer besoinId, Utilisateur manager);

@Transactional
public Besoin rejeterParManager(Integer besoinId, String motifRejet, Utilisateur manager);

@Transactional
public Besoin traiterParStock(Integer besoinId, Utilisateur gestionnaireStock);
BesoinController.java
@GetMapping
public String list(Model model);

@GetMapping("/new")
public String createForm(Model model);

@PostMapping
public String save(@ModelAttribute Besoin besoin,
                   @RequestParam("produitIds") List<Integer></integer> produitIds,
                   @RequestParam("quantites") List<Integer></integer> quantites,
                   Principal principal);

@GetMapping("/{id}")
public String detail(@PathVariable Integer id, Model model);

@PostMapping("/{id}/valider-manager")
public String validerManager(@PathVariable Integer id, Principal principal);

@PostMapping("/{id}/rejeter-manager")
public String rejeterManager(@PathVariable Integer id, @RequestParam("motif") String motif, Principal principal);

@PostMapping("/{id}/traiter-stock")
public String traiterStock(@PathVariable Integer id, Principal principal);

4. Logique métier détaillée
   creerBesoin(...) :
   Générer une référence unique (ex: BES-2026-0001).
   Associer le département du demandeur, statut = "EN_ATTENTE_MANAGER", dateCreation = LocalDateTime.now().
   Filtrer les lignes où produitId != null && quantite > 0. Refuser la sauvegarde si aucune ligne valide.
   validerParManager(besoinId, manager) :
   Vérifier que besoin.statut.equals("EN_ATTENTE_MANAGER").
   Vérifier que le manager appartient au même département (sauf rôle ADMIN).
   Passer statut = "VALIDE_MANAGER".
   traiterParStock(besoinId, gestionnaireStock) :
   Vérifier que besoin.statut.equals("VALIDE_MANAGER").
   Pour chaque DetailBesoin, consulter le Stock du département concerné via stockService.findByDepartementIdAndProduitId(...).
   Cas A — Tout est disponible (stock.quantite >= detail.quantiteDemandee pour toutes les lignes) :
   Fixer detail.quantiteAccordee = detail.quantiteDemandee.
   Passer besoin.statut = "VALIDE_STOCK".
   Appeler mouvementService.creerEtValiderSortieDepuisBesoin(besoin, gestionnaireStock) (Dev 1).
   Cas B — Stock insuffisant sur au moins une ligne :
   Passer besoin.statut = "A_ACHETER" afin que le module Achats (Dev 4) puisse le prendre en charge.

DEV 3 — Module 5 & Module 6 (Comparatif) : Fournisseurs & Aide à la Décision

1. Fichiers concernés
   SQL : sql/table.sql (Ajouter fournisseurs, fournisseur_produits)
   Models :
   src/main/java/entreprise/si/model/Fournisseur.java (Créer)
   src/main/java/entreprise/si/model/FournisseurProduit.java (Créer)
   Repositories :
   src/main/java/entreprise/si/repository/FournisseurRepository.java (Créer)
   src/main/java/entreprise/si/repository/FournisseurProduitRepository.java (Créer)
   Services & DTOs :
   src/main/java/entreprise/si/service/FournisseurService.java (Créer)
   src/main/java/entreprise/si/service/ComparatifService.java (Créer)
   src/main/java/entreprise/si/dto/OffreComparatifDTO.java (Créer)
   Controllers & Vues :
   src/main/java/entreprise/si/controller/FournisseurController.java (Créer)
   src/main/resources/templates/fournisseurs/list.html (Créer)
   src/main/resources/templates/fournisseurs/form.html (Créer)
   src/main/resources/templates/fournisseurs/catalogue.html (Créer)
   src/main/resources/templates/proformas/comparatif.html (Créer — appelé par ProformaController ou contrôleur dédié)
2. Signatures de méthodes attendues
   FournisseurService.java
   public List<Fournisseur></fournisseur> findAllWithVille();
   public Fournisseur findById(Integer id);

@Transactional
public Fournisseur save(Fournisseur fournisseur);

@Transactional
public void deleteById(Integer id);

public List<FournisseurProduit></fournisseurproduit> getCatalogueByFournisseur(Integer fournisseurId);

@Transactional
public FournisseurProduit ajouterOuModifierPrixProduit(Integer fournisseurId, Integer produitId, BigDecimal prixUnitaire);
ComparatifService.java (Contrat [INTER-MODULE] avec Dev 4)
/**

* Évalue toutes les proformas reçues pour une demande d'achat donnée
* et retourne la liste classée de la meilleure offre à la moins bonne.
  */
  public List<OffreComparatifDTO></offrecomparatifdto> comparerProformas(Integer demandeAchatId);
  OffreComparatifDTO.java
  public class OffreComparatifDTO {
  private Proforma proforma;
  private Fournisseur fournisseur;
  private BigDecimal montantTotal;       // Critère Mora (prix)
  private Double distanceKm;             // Critère Akaiky (proximité)
  private Integer delaiLivraisonJours;   // Critère rapidité
  private Double scoreGlobal;            // Score pondéré sur 100
  private boolean meilleurPrix;          // Badge "Mora"
  private boolean plusProche;            // Badge "Akaiky"
  private boolean recommande;            // Meilleur score global
  }

3. Logique métier détaillée
   Critères Mora et Akaiky sur le référentiel Fournisseurs :
   Fournisseur porte une relation @ManyToOne vers Ville (table existante villes), un champ distanceKm (Double), delaiMoyenJours (Integer), conditionsPaiement (String).
   FournisseurProduit associe (fournisseur_id, produit_id) à un prixUnitaire (BigDecimal) pour pré-remplir ou référencer les prix catalogue (Mora).
   Algorithme de scoring dans ComparatifService.comparerProformas(demandeAchatId) :
   Charger toutes les Proforma de la DemandeAchat ayant le statut "RECUE" via ProformaRepository (Dev 4).
   Calculer pour chaque proforma :
   montantTotal = sum(detail.quantite * detail.prixUnitaire).
   distanceKm = fournisseur.getDistanceKm() != null ? fournisseur.getDistanceKm() : 999.0.
   delaiLivraisonJours = proforma.getDelaiLivraisonJours() != null ? proforma.getDelaiLivraisonJours() : 30.
   Normaliser chaque critère entre 0 et 1 par rapport au minimum et maximum des offres concurrentes :
   $\text{ScorePrix} = \frac{\text{MinPrix}}{\text{PrixOffre}}$ (poids 50% — Mora)
   $\text{ScoreDistance} = \frac{\text{MinDistance}}{\text{DistanceOffre}}$ (poids 30% — Akaiky)
   $\text{ScoreDelai} = \frac{\text{MinDelai}}{\text{DelaiOffre}}$ (poids 20%)
   $\text{ScoreGlobal} = (0.5 \times \text{ScorePrix} + 0.3 \times \text{ScoreDistance} + 0.2 \times \text{ScoreDelai}) \times 100$.
   Trier par scoreGlobal décroissant, marquer meilleurPrix = true sur le coût le plus bas, plusProche = true sur la distance la plus faible et recommande = true sur le 1er du classement.
   Vue proformas/comparatif.html :
   Afficher le tableau comparatif avec les badges visuels (Mora, Akaiky, Recommandé) et un formulaire POST /bons-commande/generer/{proformaId} pointant vers le contrôleur de Dev 4.

DEV 4 — Module 6 : Achats, Proformas (SMTP) & Bons de Commande

1. Fichiers concernés
   SQL : sql/table.sql (Ajouter demandes_achat, details_demande_achat, proformas, details_proforma, bons_commande, details_bon_commande)
   Models :
   DemandeAchat.java, DetailDemandeAchat.java (Créer)
   Proforma.java, DetailProforma.java (Créer)
   BonCommande.java, DetailBonCommande.java (Créer)
   Repositories :
   DemandeAchatRepository.java, ProformaRepository.java, BonCommandeRepository.java (Créer)
   Services :
   EmailService.java (Créer — partagé avec Dev 5)
   DemandeAchatService.java (Créer)
   ProformaService.java (Créer)
   BonCommandeService.java (Créer)
   Controllers & Vues :
   DemandeAchatController.java + templates/demandes-achat/list.html, form.html
   ProformaController.java + templates/proformas/list.html, form.html
   BonCommandeController.java + templates/bons-commande/list.html, detail.html
2. Statuts normalisés
   DemandeAchat : BROUILLON $\rightarrow$ EN_CONSULTATION $\rightarrow$ COMMANDEE
   Proforma : ENVOYEE (mail envoyé au fournisseur) $\rightarrow$ RECUE (prix saisis) $\rightarrow$ RETENUE / REJETEE
   BonCommande : EMIS $\rightarrow$ ENVOYE $\rightarrow$ RECEPTIONNE_PARTIEL / LIVRE
3. Signatures de méthodes attendues
   EmailService.java (Contrat [INTER-MODULE] avec Dev 5)
   @Async
   public void envoyerEmailSimple(String destinataire, String sujet, String contenuTexte);

@Async
public void envoyerDemandeProforma(Proforma proforma);

@Async
public void envoyerBonCommande(BonCommande bonCommande);
DemandeAchatService.java
@Transactional
public DemandeAchat creerDepuisBesoins(List<Integer></integer> besoinIds, Utilisateur acheteur);

public List<DemandeAchat></demandeachat> findAll();
public DemandeAchat findByIdWithDetails(Integer id);
ProformaService.java
@Transactional
public List<Proforma></proforma> lancerConsultationFournisseurs(Integer demandeAchatId, List<Integer></integer> fournisseurIds);

@Transactional
public Proforma enregistrerReponseFournisseur(Integer proformaId, Integer delaiLivraisonJours, Map<Integer, BigDecimal> prixParProduitId);

/**

* [INTER-MODULE] Utilisé par Dev 3 (ComparatifService).
  */
  public List<Proforma></proforma> findRecuesByDemandeAchatId(Integer demandeAchatId);
  BonCommandeService.java
  @Transactional
  public BonCommande genererDepuisProforma(Integer proformaId, Utilisateur acheteur);

public BonCommande findByIdWithDetails(Integer id);
public List<BonCommande></boncommande> findAll();

4. Logique métier détaillée
   Consolidation des besoins (creerDepuisBesoins) :
   Récupérer les Besoin sélectionnés (statut A_ACHETER).
   Regrouper leurs DetailBesoin par produit_id en additionnant les quantités demandées pour générer les DetailDemandeAchat.
   Générer une référence DA-2026-XXXX et sauvegarder la DemandeAchat.
   Envoi des demandes de Proforma (lancerConsultationFournisseurs) :
   Pour chaque fournisseurId sélectionné, créer une Proforma (statut = "ENVOYEE") contenant les lignes produits de la DemandeAchat (sans prix).
   Appeler emailService.envoyerDemandeProforma(proforma) pour envoyer le mail SMTP de demande de devis au fournisseur.
   Passer demandeAchat.statut = "EN_CONSULTATION".
   Saisie de la réponse fournisseur (enregistrerReponseFournisseur) :
   Mettre à jour chaque DetailProforma.prixUnitaire et proforma.delaiLivraisonJours.
   Calculer proforma.montantTotal et passer proforma.statut = "RECUE".
   Génération du Bon de Commande (genererDepuisProforma) :
   Déclenché depuis /proformas/comparatif (Dev 3) via POST /bons-commande/generer/{proformaId}.
   Passer la proforma gagnante à RETENUE et toutes les autres proformas de la même DemandeAchat à REJETEE.
   Créer le BonCommande (BC-2026-XXXX, statut = "EMIS") en copiant les lignes, quantités et prix unitaires de la proforma retenue.
   Passer demandeAchat.statut = "COMMANDEE".

DEV 5 — Module 7 : Réception, Litiges (PBM) & Facturation (Contrôle 3 Voies)

1. Fichiers concernés
   SQL : sql/table.sql (Ajouter bons_reception, details_bon_reception, bons_retour, details_bon_retour, factures, details_facture)
   Models :
   BonReception.java, DetailBonReception.java (Créer)
   BonRetour.java, DetailBonRetour.java (Créer)
   Facture.java, DetailFacture.java (Créer)
   Repositories :
   BonReceptionRepository.java, BonRetourRepository.java, FactureRepository.java (Créer)
   Services :
   BonReceptionService.java (Créer)
   BonRetourService.java (Créer)
   FactureService.java (Créer)
   Controllers & Vues :
   BonReceptionController.java + templates/bons-reception/list.html, form.html
   BonRetourController.java + templates/bons-retour/list.html, form.html
   FactureController.java + templates/factures/list.html, form.html
2. Statuts normalisés
   BonReception : CONFORME (livraison 100% conforme au BC) ou PBM (écart quantité ou produit défectueux).
   BonRetour : EMIS $\rightarrow$ ENVOYE_FOURNISSEUR $\rightarrow$ CLOTURE (avoir ou remplacement reçu).
   Facture : EN_ATTENTE_CONTROLE $\rightarrow$ VALIDEE (contrôle 3 voies OK) ou LITIGE (écart détecté) $\rightarrow$ PAYEE.
3. Signatures de méthodes attendues
   BonReceptionService.java
   @Transactional
   public BonReception enregistrerReception(Integer bonCommandeId,
   Integer departementId,
   String numeroBlFournisseur,
   Map<Integer, Integer> quantitesRecuesParProduitId,
   Map<Integer, String> observationsParProduitId,
   Utilisateur receptionnaire);
   BonRetourService.java
   @Transactional
   public BonRetour creerBonRetourDepuisReception(Integer bonReceptionId, String motifGeneral, Utilisateur auteur);
   FactureService.java
   @Transactional
   public Facture enregistrerEtControlerFacture(Facture facture, List<DetailFacture></detailfacture> lignesFacture);

public boolean verifierControleTroisVoies(Facture facture);

@Transactional
public Facture marquerCommePayee(Integer factureId, Utilisateur comptable);

public List<Facture></facture> rechercherFactures(Integer fournisseurId, String statut, LocalDate echeanceMax);

4. Logique métier détaillée
   Contrôle à la réception (enregistrerReception) :
   Charger le BonCommande et comparer pour chaque produit quantiteCommandee vs quantiteRecue.
   Créer BonReception (BR-2026-XXXX) et ses DetailBonReception.
   Si toutes les lignes ont quantiteRecue == quantiteCommandee et aucune anomalie :
   bonReception.statut = "CONFORME".
   bonCommande.statut = "LIVRE".
   Appeler mouvementService.creerEtValiderEntreeDepuisReception(bonReception, receptionnaire) (Dev 1) pour incrémenter le stock.
   Si au moins une ligne a quantiteRecue < quantiteCommandee ou un défaut signalé :
   bonReception.statut = "PBM".
   Si une partie des produits est saine et reçue, créditer le stock uniquement pour les quantités conformes reçues, puis rediriger vers la création d'un BonRetour (PBM).
   Gestion des litiges PBM (creerBonRetourDepuisReception) :
   Créer BonRetour (RET-2026-XXXX) pour les quantités manquantes ou défectueuses (quantiteManquante = quantiteCommandee - quantiteRecue).
   Appeler emailService.envoyerEmailSimple(...) (Dev 4) pour notifier automatiquement le fournisseur de la non-conformité / demande d'avoir.
   Contrôle 3 voies comptable (verifierControleTroisVoies) :
   Comparer les 3 documents liés au même BonCommande :
   Bon de Commande (BC) : prix unitaires négociés et quantités commandées.
   Bon(s) de Réception (BR) : quantités effectivement acceptées en stock (déduction faite des BonRetour non remplacés).
   Facture Fournisseur (Facture) : quantités facturées et prix unitaires facturés.
   Règle de validation :
   Pour chaque produit de la facture : qteFacturee <= qteAccepteeEnReception ET prixUnitaireFacture.compareTo(prixUnitaireBC) == 0.
   Si conforme $\rightarrow$ facture.statut = "VALIDEE" (prête pour paiement par le COMPTABLE).
   Sinon $\rightarrow$ facture.statut = "LITIGE" avec enregistrement du motif de l'écart (ex: "Quantité facturée supérieure à la quantité réceptionnée" ou "Écart de prix unitaire avec le BC").

Matrice Récapitulative des Dépendances Inter-Modules
Appelant (Module)	Service appelé (Cible)	Méthode exacte	Moment du déclenchement
Dev 2 (Module 4)	Dev 1 (MouvementService)	creerEtValiderSortieDepuisBesoin(Besoin, Utilisateur)	Besoin validé en stock (VALIDE_STOCK)
Dev 4 (Module 6)	Dev 2 (BesoinRepository)	findBesoinsAAcheter()	Création d'une demande d'achat consolidée
Dev 3 (Module 6)	Dev 4 (ProformaService)	findRecuesByDemandeAchatId(Integer)	Affichage du comparatif multicritères
Dev 3 (Vue Comparatif)	Dev 4 (BonCommandeController)	POST /bons-commande/generer/{proformaId}	Sélection du fournisseur gagnant
Dev 5 (Module 7)	Dev 1 (MouvementService)	creerEtValiderEntreeDepuisReception(BonReception, Utilisateur)	Réception BL validée (CONFORME)
Dev 5 (Module 7)	Dev 4 (EmailService)	envoyerEmailSimple(String, String, String)	Émission d'un bon de retour (PBM)
