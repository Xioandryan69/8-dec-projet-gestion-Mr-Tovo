# Cahier de réalisation — Gestion des fournisseurs et aide à la décision

## 1. Objectif général

Développer un module Spring Boot permettant de gérer les fournisseurs et d'aider les utilisateurs à choisir les meilleurs fournisseurs pour une demande d'achat.

Le module doit assurer :

1. Le CRUD complet des fournisseurs.
2. La recherche et le filtrage des fournisseurs.
3. La gestion de leurs catégories.
4. La récupération des demandes d'achat et de leurs critères.
5. La récupération des réponses des fournisseurs.
6. La comparaison des fournisseurs selon plusieurs critères.
7. Le calcul des scores et le classement des fournisseurs.
8. L'affichage des résultats dans Thymeleaf.
9. L'intégration avec la Personne 3.

---

# 2. Contraintes fondamentales

## 2.1. Conservation de la base de données

- [x] Conserver intégralement les 26 tables existantes.
- [x] Ne modifier aucune table.
- [x] Ne modifier aucune colonne.
- [x] Ne modifier aucune clé primaire ou étrangère.
- [x] Ne créer aucune table supplémentaire.
- [x] Ne créer aucune relation SQL supplémentaire.
- [x] Réutiliser les tables intermédiaires existantes.
- [x] Respecter les relations Many-to-Many.
- [x] Respecter les relations One-to-Many et Many-to-One.
- [x] Utiliser les données existantes pour réaliser les calculs.

## 2.2. Architecture technique

Respecter la séparation suivante :

```text
Entity
   ↓
Repository
   ↓
Service
   ↓
Controller
   ↓
Thymeleaf
```

Les DTO servent à transporter les données entre les différentes couches.

- [x] Aucun calcul métier dans le Controller.
- [x] Aucune requête SQL dans le Controller.
- [x] Aucun calcul de score dans Thymeleaf.
- [x] Les repositories sont responsables de l'accès aux données.
- [x] Les services sont responsables des règles métier.
- [x] Les DTO sont responsables du transfert des résultats.

---

# 3. Décisions techniques à prendre avant le développement

Ces décisions doivent être prises pour éviter les incohérences pendant l'implémentation.

## 3.1. Gestion des fournisseurs

La table `fournisseurs` contient :

- `id`
- `nom`
- `email`
- `telephone`
- `adresse`
- `ville_id`
- `statut_risque`
- `date_creation`

Décisions :

- [x] Utiliser `id` comme identifiant technique.
- [x] Utiliser `email` comme identifiant métier unique.
- [x] Utiliser `statutRisque` pour distinguer NORMAL, A_RISQUE et BLOQUE.
- [x] Ne pas inventer un champ `actif` dans Fournisseur.
- [x] Considérer un fournisseur BLOQUE comme non éligible.
- [x] Définir les règles applicables aux fournisseurs A_RISQUE.
- [x] Utiliser `dateCreation` comme date d'enregistrement.
- [x] Utiliser `ville_id` pour la localisation.

## 3.2. Gestion des catégories

Utiliser la relation existante :

```text
fournisseurs
      |
      | Many-to-Many
      |
categorie_fournisseurs
      |
      |
categories
```

Décisions :

- [ ] Utiliser `@ManyToMany`.
- [ ] Utiliser `@JoinTable`.
- [ ] Définir `fournisseurs_id` comme `joinColumn`.
- [ ] Définir `categorie_id` comme `inverseJoinColumn`.
- [x] Ne pas créer une nouvelle table de liaison.
- [x] Ne pas créer une entité intermédiaire inutile.
- [x] Utiliser les catégories pour évaluer les spécialités des fournisseurs.

## 3.3. Gestion des délais et conditions de paiement

Ne pas ajouter ces informations dans `fournisseurs`.

Utiliser les tables :

- `criteres`
- `demande_achat_criteres`
- `fournisseur_reponse_criteres`

Décisions :

- [x] Identifier le critère Délai.
- [ ] Identifier le critère Conditions de paiement.
- [ ] Identifier le critère Garantie, si utilisé.
- [x] Récupérer les valeurs demandées.
- [x] Récupérer les valeurs proposées.
- [x] Comparer les deux valeurs.
- [ ] Traiter les critères facultatifs et obligatoires séparément.

**Important :** définir des libellés normalisés ou des identifiants de critères stables. Ne pas dépendre de plusieurs variantes orthographiques d'un même libellé.

## 3.4. Gestion des prix

Les prix proposés doivent être récupérés dans :

```text
fournisseur_reponse_criteres
```

Le prix de référence peut être utilisé lorsqu'il est réellement disponible dans les données du projet.

Décisions :

- [x] Identifier le critère Prix.
- [x] Utiliser les prix proposés par les fournisseurs.
- [x] Convertir les prix en `BigDecimal`.
- [x] Ne pas utiliser `Double` pour les calculs monétaires.
- [x] Vérifier que les prix sont strictement positifs.
- [x] Comparer les prix pour un même produit.
- [x] Prendre en compte les quantités demandées.
- [x] Traiter les prix absents comme des données manquantes.
- [x] Ne pas inventer `Produit.prixAchat`.
- [x] Ne pas inventer un coût unitaire dans `DetailsMouvement`.

## 3.5. Gestion des fournisseurs comparés

Décision :

- [x] Comparer uniquement les fournisseurs sollicités pour la demande, via `fournisseur_demandes`.
- [x] Ne pas considérer automatiquement tous les fournisseurs de la base.
- [x] Identifier les fournisseurs ayant répondu.
- [x] Exclure les réponses annulées ou rejetées selon les règles métier.
- [x] Distinguer les réponses reçues des réponses incomplètes.
- [x] Signaler les fournisseurs qui n'ont pas répondu.

---

# 4. Couche Entity — Modélisation JPA

Dossier : `entity/`

Vérifier d'abord les entités déjà existantes avant de créer de nouvelles classes.

## 4.1. Fournisseur

Fichier : `Fournisseur.java`

- [x] Mapper `fournisseurs`.
- [x] Déclarer les attributs correspondant exactement aux colonnes.
- [x] Déclarer `@ManyToOne` vers `Ville`.
- [ ] Déclarer `@ManyToMany` vers `Categorie`.
- [x] Définir la table intermédiaire `categorie_fournisseurs`.
- [x] Mapper `statut_risque` correctement.
- [x] Mapper `date_creation`.
- [x] Ajouter les constructeurs, getters et setters.
- [x] Ajouter les validations nécessaires.

## 4.2. Ville et Province

Fichiers :

- `Ville.java`
- `Province.java`

Ville :

- [x] Mapper `villes`.
- [x] Déclarer `@ManyToOne` vers Province.
- [ ] Déclarer éventuellement `@OneToMany` vers Fournisseur.
- [ ] Déclarer éventuellement `@OneToMany` vers Departement.

Province :

- [x] Mapper `provinces`.
- [ ] Déclarer `@OneToMany` vers Ville.

## 4.3. Categorie

Fichier : `Categorie.java`

- [x] Mapper `categories`.
- [x] Déclarer les attributs existants.
- [ ] Déclarer `@ManyToMany(mappedBy = "categories")`.
- [ ] Vérifier le nom de la propriété propriétaire de la relation.

## 4.4. Departement

Fichier : `Departement.java`

- [x] Mapper `departements`.
- [x] Déclarer `@ManyToOne` vers Ville.
- [x] Déclarer `@ManyToOne` vers Employe pour le manager.

## 4.5. DemandeAchat

Fichier : `DemandeAchat.java`

- [x] Mapper `demandes_achat`.
- [x] Déclarer `@ManyToOne` vers Departement.
- [x] Déclarer `@ManyToOne` vers Utilisateur.
- [x] Déclarer `@OneToMany` vers DetailsDemandeAchat.

## 4.6. DetailsDemandeAchat

Fichier : `DetailsDemandeAchat.java`

- [x] Mapper `details_demande_achat`.
- [x] Déclarer `@ManyToOne` vers DemandeAchat.
- [x] Déclarer `@ManyToOne` vers Produit.
- [x] Déclarer `@OneToMany` vers DemandeAchatCritere.
- [ ] Déclarer les relations avec les détails de réponse fournisseur.

## 4.7. Critere et DemandeAchatCritere

Fichiers :

- `Critere.java`
- `DemandeAchatCritere.java`

Critere :

- [x] Mapper `criteres`.
- [x] Déclarer `id` et `libelle`.

DemandeAchatCritere :

- [x] Mapper `demande_achat_criteres`.
- [x] Déclarer `@ManyToOne` vers DetailsDemandeAchat.
- [x] Déclarer `@ManyToOne` vers Critere.
- [x] Déclarer `valeur`.

## 4.8. FournisseurDemande

Fichier : `FournisseurDemande.java`

- [x] Mapper `fournisseur_demandes`.
- [x] Déclarer `@ManyToOne` vers DemandeAchat.
- [x] Déclarer `@ManyToOne` vers Fournisseur.
- [x] Déclarer `@OneToMany` vers DetailsFournisseurDemande.
- [x] Déclarer `@OneToOne` vers FournisseurReponse.

## 4.9. DetailsFournisseurDemande

Fichier : `DetailsFournisseurDemande.java`

- [x] Mapper `details_fournisseur_demande`.
- [x] Déclarer `@ManyToOne` vers FournisseurDemande.
- [x] Déclarer `@ManyToOne` vers DetailsDemandeAchat.
- [x] Déclarer `statut`.

## 4.10. FournisseurReponse

Fichier : `FournisseurReponse.java`

- [x] Mapper `fournisseur_reponses`.
- [x] Déclarer `@OneToOne` vers FournisseurDemande.
- [x] Déclarer `@OneToMany` vers DetailsFournisseurReponse.
- [x] Déclarer `dateReponse`.
- [x] Déclarer `statut`.
- [x] Déclarer `pathDocument`.

## 4.11. DetailsFournisseurReponse

Fichier : `DetailsFournisseurReponse.java`

- [x] Mapper `details_fournisseur_reponse`.
- [x] Déclarer `@ManyToOne` vers FournisseurReponse.
- [x] Déclarer `@ManyToOne` vers DetailsDemandeAchat.
- [x] Déclarer `@OneToMany` vers FournisseurReponseCritere.
- [x] Déclarer `statut`.

## 4.12. FournisseurReponseCritere

Fichier : `FournisseurReponseCritere.java`

- [x] Mapper `fournisseur_reponse_criteres`.
- [x] Déclarer `@ManyToOne` vers DetailsFournisseurReponse.
- [x] Déclarer `@ManyToOne` vers Critere.
- [x] Déclarer `valeur`.

## 4.13. Produit et mouvements

- [x] Vérifier `Produit.java`.
- [x] Vérifier `Mouvement.java`.
- [ ] Vérifier `DetailsMouvement.java`.
- [ ] Vérifier leurs relations avec les catégories.
- [x] Vérifier les données réellement disponibles pour les historiques de prix.

---

# 5. Couche Repository — Requêtes et jointures

Dossier : `repository/`

## 5.1. FournisseurRepository

Méthodes à développer :

```java
List<Fournisseur> findAll();

Optional<Fournisseur> findById(Integer id);

Optional<Fournisseur> findByEmail(String email);

boolean existsByEmail(String email);

List<Fournisseur> findByNomContainingIgnoreCase(String nom);

List<Fournisseur> findByStatutRisque(...);
```

Jointure de localisation :

```java
@Query("""
    SELECT DISTINCT f
    FROM Fournisseur f
    JOIN FETCH f.ville v
    JOIN FETCH v.province p
""")
List<Fournisseur> findAllWithVilleAndProvince();
```

Autres requêtes :

- [x] Récupérer les fournisseurs avec leurs catégories.
- [x] Récupérer un fournisseur par identifiant avec ses catégories.
- [x] Rechercher les fournisseurs par ville.
- [x] Rechercher les fournisseurs par catégorie.
- [x] Rechercher les fournisseurs par statut de risque.

Attention : éviter les jointures simultanées de plusieurs collections `List` en FETCH. Utiliser des requêtes dédiées ou des projections pour éviter les problèmes de pagination et de duplication.

## 5.2. VilleRepository

- [x] `findAll()`
- [x] `findById(...)`
- [x] Rechercher les villes par province.
- [x] Récupérer une ville avec sa province.

## 5.3. ProvinceRepository

- [x] `findAll()`
- [x] `findById(...)`

## 5.4. CategorieRepository

- [x] `findAll()`
- [x] `findById(...)`
- [x] Rechercher les catégories actives.
- [x] Rechercher les catégories par libellé.

## 5.5. DemandeAchatRepository

- [x] Récupérer une demande par identifiant.
- [x] Récupérer une demande avec son département.
- [x] Récupérer son département avec sa ville.
- [x] Récupérer la province de la ville.
- [x] Récupérer les lignes de la demande.
- [x] Récupérer les produits des lignes.
- [x] Récupérer les catégories des produits.

## 5.6. DetailsDemandeAchatRepository

- [x] Récupérer les lignes d'une demande.
- [x] Récupérer les produits concernés.
- [x] Récupérer les quantités.
- [x] Récupérer les critères de chaque ligne.

## 5.7. DemandeAchatCritereRepository

- [x] Récupérer les critères d'une ligne.
- [x] Rechercher un critère par identifiant.
- [x] Rechercher les valeurs demandées.
- [ ] Rechercher les critères par libellé normalisé selon les règles du projet.

## 5.8. FournisseurDemandeRepository

- [x] Récupérer les fournisseurs sollicités pour une demande.
- [ ] Récupérer les demandes d'un fournisseur.
- [ ] Récupérer les demandes selon leur statut.
- [ ] Récupérer les fournisseurs ayant répondu.
- [ ] Récupérer les fournisseurs sans réponse.

## 5.9. FournisseurReponseRepository

- [x] Récupérer les réponses d'une demande.
- [ ] Récupérer les réponses d'un fournisseur.
- [x] Récupérer une réponse par identifiant.
- [ ] Récupérer les réponses reçues.
- [ ] Récupérer les réponses retenues.
- [ ] Récupérer les réponses rejetées.

## 5.10. DetailsFournisseurReponseRepository

- [ ] Récupérer les lignes d'une réponse.
- [ ] Récupérer les produits proposés.
- [ ] Récupérer les critères proposés.
- [ ] Récupérer les statuts des lignes.

## 5.11. FournisseurReponseCritereRepository

- [x] Récupérer les critères d'une ligne de réponse.
- [x] Récupérer les valeurs proposées.
- [x] Rechercher le prix proposé.
- [x] Rechercher le délai proposé.
- [ ] Rechercher les conditions de paiement.
- [x] Récupérer les critères selon leur identifiant.

## 5.12. DetailsMouvementRepository

- [ ] Récupérer les entrées d'un produit.
- [ ] Filtrer les mouvements de type `ENTREE`.
- [ ] Filtrer les mouvements de statut `VALIDE`.
- [ ] Trier par date décroissante.
- [ ] Exploiter les éventuels coûts uniquement s'ils existent réellement dans les données.

---

# 6. Couche Service — Gestion des fournisseurs

## 6.1. FournisseurService

Fichier : `FournisseurService.java`

### CRUD

```java
Fournisseur creerFournisseur(Fournisseur fournisseur);

Fournisseur modifierFournisseur(
    Integer id,
    Fournisseur fournisseur
);

void supprimerFournisseur(Integer id);

Fournisseur getFournisseurById(Integer id);

List<Fournisseur> getAllFournisseurs();
```

### Recherche et filtrage

```java
List<Fournisseur> rechercherParNom(String nom);

List<Fournisseur> rechercherParVille(Integer villeId);

List<Fournisseur> rechercherParCategorie(Integer categorieId);

List<Fournisseur> rechercherParStatutRisque(String statut);
```

### Gestion des catégories

- [x] Associer plusieurs catégories.
- [x] Remplacer les catégories d'un fournisseur.
- [x] Retirer une catégorie.
- [x] Vérifier l'existence des catégories.
- [x] Éviter les doublons.
- [x] Enregistrer les associations dans `categorie_fournisseurs`.

### Validations

- [x] Vérifier le nom.
- [x] Vérifier le format de l'email.
- [x] Vérifier l'unicité de l'email.
- [x] Vérifier l'existence de la ville.
- [x] Vérifier les catégories.
- [x] Vérifier le statut de risque.
- [x] Empêcher les suppressions incompatibles avec les clés étrangères existantes.

---

# 7. Couche Service — Moteur d'évaluation

## 7.1. FournisseurCritereService

Fichier : `FournisseurCritereService.java`

### Méthode publique obligatoire

```java
public List<FournisseurScoreDTO> evaluerFournisseurs(
    DemandeAchat demande
);
```

Cette méthode est le point de jonction avec la Personne 3.

### Méthodes privées recommandées

```java
private void validerDemande(DemandeAchat demande);

private List<FournisseurDemande> recupererFournisseursSolicites(
    Integer demandeId
);

private List<DetailsDemandeAchat> recupererLignesDemande(
    Integer demandeId
);

private Double calculerScorePrix(...);

private Double calculerScoreProximite(...);

private Double calculerScoreDelai(...);

private Double calculerScoreSpecialite(...);

private Double calculerScoreGlobal(...);

private boolean verifierConformite(...);

private boolean verifierOffreComplete(...);

private String genererJustification(...);
```

Les signatures exactes pourront être adaptées aux DTO et aux entités existantes.

## 7.2. Étape 1 — Préparation des données

- [x] Vérifier la demande.
- [x] Récupérer son département.
- [x] Récupérer sa ville et sa province.
- [x] Récupérer toutes les lignes.
- [x] Récupérer les produits.
- [x] Récupérer les catégories.
- [x] Récupérer les critères demandés.
- [x] Récupérer les fournisseurs sollicités.
- [x] Récupérer leurs réponses.
- [x] Récupérer les critères proposés.

## 7.3. Étape 2 — Éligibilité

- [x] Exclure les fournisseurs BLOQUE.
- [x] Définir la règle applicable aux fournisseurs A_RISQUE.
- [x] Vérifier que la réponse est reçue.
- [x] Exclure les réponses rejetées ou annulées.
- [x] Vérifier les lignes proposées.
- [x] Identifier les réponses incomplètes.
- [x] Identifier les offres partielles.

Ne pas confondre absence de réponse, réponse incomplète et réponse non conforme.

## 7.4. Étape 3 — Score Prix (Mora)

- [x] Identifier le critère Prix.
- [x] Récupérer le prix proposé pour chaque produit.
- [x] Comparer uniquement les offres portant sur le même produit.
- [x] Multiplier le prix unitaire par la quantité demandée.
- [x] Calculer le montant total.
- [x] Identifier le prix minimum.
- [x] Calculer le score.

Formule :

```text
ScorePrix =
(PrixMinimum / PrixFournisseur) * 100
```

Utiliser `BigDecimal` pour les montants.

Décisions :

- [x] Ne jamais remplacer un prix absent par zéro.
- [x] Ne pas comparer les prix de produits différents.
- [ ] Définir la gestion des frais supplémentaires si ces informations sont disponibles.
- [x] Définir la gestion des offres partielles.
- [x] Ne pas considérer une offre incomplète comme automatiquement moins chère.

## 7.5. Étape 4 — Score Proximité (Akaiky)

Comparer :

```text
Demande
  → Departement
  → Ville
  → Province

Fournisseur
  → Ville
  → Province
```

Barème initial :

| Localisation | Score |
|---|---:|
| Même ville | 100 |
| Même province | 60 |
| Autre province | 20 |

- [x] Récupérer la localisation du demandeur.
- [x] Récupérer la localisation du fournisseur.
- [x] Comparer les identifiants des villes.
- [x] Comparer les identifiants des provinces.
- [x] Gérer les localisations manquantes.

## 7.6. Étape 5 — Score Délai

- [x] Identifier le critère Délai.
- [x] Récupérer la valeur demandée.
- [x] Récupérer la valeur proposée.
- [x] Convertir les valeurs en jours.
- [x] Vérifier la conformité au délai maximum.
- [x] Favoriser les délais courts.
- [x] Calculer un score de 0 à 100.

Exemple de formule possible :

```text
ScoreDelai =
(DélaiMinimum / DélaiFournisseur) * 100
```

Si le délai proposé dépasse le délai maximum exigé, signaler la non-conformité. Ne pas laisser un excellent score sur les autres critères masquer une exigence obligatoire non respectée.

## 7.7. Étape 6 — Score Spécialité

- [x] Récupérer les catégories des produits demandés.
- [x] Récupérer les catégories du fournisseur.
- [x] Comparer les identifiants des catégories.
- [x] Identifier les correspondances.
- [x] Calculer le taux de correspondance.

Formule possible :

```text
ScoreSpecialite =
(Nombre de produits correspondants
 / Nombre de produits demandés) * 100
```

## 7.8. Étape 7 — Autres critères métier

- [x] Comparer les conditions de paiement.
- [x] Comparer les garanties.
- [x] Comparer les autres critères présents dans `criteres`.
- [ ] Distinguer les critères obligatoires des critères facultatifs.
- [x] Ajouter les résultats dans la justification.

Les autres critères ne doivent pas être ajoutés arbitrairement au score global. Définir leur importance avant de les intégrer à la pondération.

## 7.9. Étape 8 — Score global

Pondération initiale à valider :

| Critère | Poids |
|---|---:|
| Prix | 40 % |
| Proximité | 20 % |
| Délai | 25 % |
| Spécialité | 15 % |
| Total | 100 % |

Formule :

```text
ScoreGlobal =
    ScorePrix * 0.40
  + ScoreProximite * 0.20
  + ScoreDelai * 0.25
  + ScoreSpecialite * 0.15
```

- [x] Calculer chaque score.
- [x] Vérifier les données manquantes.
- [x] Appliquer les règles de conformité.
- [x] Agréger les résultats de toutes les lignes.
- [x] Pondérer les résultats par les quantités ou les montants selon la règle retenue.
- [x] Trier par score décroissant.
- [x] Départager les égalités selon des règles explicites.

## 7.10. Étape 9 — Justifications

- [x] Expliquer les avantages du fournisseur.
- [x] Afficher son prix total.
- [x] Afficher sa proximité.
- [x] Afficher son délai.
- [x] Afficher sa spécialité.
- [x] Signaler les critères non respectés.
- [x] Signaler les valeurs manquantes.
- [x] Expliquer pourquoi un fournisseur est mieux classé.

---

# 8. Couche DTO

Dossier : `dto/`

## 8.1. FournisseurScoreDTO

Fichier : `FournisseurScoreDTO.java`

Attributs recommandés :

```java
private Integer fournisseurId;
private String nomFournisseur;

private BigDecimal montantTotal;

private Double scorePrix;
private Double scoreProximite;
private Double scoreDelai;
private Double scoreSpecialite;
private Double scoreTotal;

private boolean offreComplete;
private boolean conforme;

private Integer nombreProduitsDemandes;
private Integer nombreProduitsProposes;

private String ville;
private String province;

private List<String> avantages;
private List<String> avertissements;

private String justification;
```

Ne pas transmettre inutilement des entités JPA complètes dans les DTO.

## 8.2. FournisseurFormDTO

- [ ] Nom.
- [ ] Email.
- [ ] Téléphone.
- [ ] Adresse.
- [ ] Identifiant de ville.
- [ ] Liste des identifiants de catégories.
- [ ] Statut de risque.

## 8.3. CritereComparaisonDTO

- [ ] Libellé du critère.
- [ ] Valeur demandée.
- [ ] Valeur proposée.
- [ ] Score obtenu.
- [ ] Conformité.
- [ ] Justification.

## 8.4. FournisseurComparaisonDTO

- [ ] Identifiant de demande.
- [ ] Nombre de fournisseurs évalués.
- [ ] Liste des résultats.
- [ ] Meilleur fournisseur.
- [ ] Date d'évaluation.

---

# 9. Couche Controller

Fichier : `FournisseurController.java`

## 9.1. Routes CRUD

| Méthode HTTP | URL | Fonction |
|---|---|---|
| GET | `/fournisseurs` | Liste |
| GET | `/fournisseurs/nouveau` | Formulaire |
| POST | `/fournisseurs` | Création |
| GET | `/fournisseurs/{id}` | Détails |
| GET | `/fournisseurs/{id}/modifier` | Modification |
| POST | `/fournisseurs/{id}/modifier` | Enregistrement |
| POST | `/fournisseurs/{id}/supprimer` | Suppression |

## 9.2. Routes de recherche

| Méthode HTTP | URL | Fonction |
|---|---|---|
| GET | `/fournisseurs/recherche` | Recherche par nom |
| GET | `/fournisseurs/filtrer` | Filtrage |
| GET | `/fournisseurs/ville/{id}` | Filtrer par ville |
| GET | `/fournisseurs/categorie/{id}` | Filtrer par catégorie |

## 9.3. Routes de comparaison

| Méthode HTTP | URL | Fonction |
|---|---|---|
| GET | `/fournisseurs/comparaison/{demandeId}` | Page de comparaison |
| GET | `/fournisseurs/comparaison/{demandeId}/resultats` | Résultats de comparaison |

Responsabilités :

- [x] Récupérer les paramètres.
- [x] Valider les formulaires.
- [x] Appeler les services.
- [x] Ajouter les données au Model.
- [x] Retourner les vues.
- [x] Gérer les redirections.
- [ ] Afficher les messages de confirmation.
- [x] Gérer les erreurs.

---

# 10. Couche Thymeleaf

Dossier : `templates/fournisseurs/`

## 10.1. list.html

- [x] Tableau des fournisseurs.
- [x] Nom.
- [x] Email.
- [x] Téléphone.
- [x] Ville.
- [x] Province.
- [x] Catégories.
- [x] Statut de risque.
- [x] Bouton Ajouter.
- [x] Bouton Modifier.
- [x] Bouton Supprimer.
- [x] Recherche.
- [x] Filtres.
- [x] Pagination.

## 10.2. form.html

- [x] Champ nom.
- [x] Champ email.
- [x] Champ téléphone.
- [x] Champ adresse.
- [x] Sélection de ville.
- [x] Sélection multiple des catégories.
- [x] Sélection du statut de risque.
- [x] Validation.
- [x] Affichage des erreurs.
- [x] Réutilisation pour création et modification.

## 10.3. detail.html

- [x] Affichage des informations du fournisseur.
- [x] Affichage de sa localisation.
- [x] Affichage des catégories.
- [x] Affichage de son statut de risque.
- [ ] Affichage de ses demandes associées si nécessaire.

## 10.4. fragments/comparaison.html

- [x] Tableau de comparaison.
- [x] Classement.
- [x] Score Prix.
- [x] Score Proximité.
- [x] Score Délai.
- [x] Score Spécialité.
- [x] Score global.
- [x] Montant total.
- [x] Conformité.
- [x] Offre complète ou partielle.
- [x] Justification.
- [x] Avertissements.
- [x] Mise en évidence du meilleur fournisseur.

---

# 11. Jointures utiles — Vue récapitulative

## 11.1. Fournisseur et localisation

```sql
SELECT f.*, v.libelle, p.libelle
FROM fournisseurs f
JOIN villes v ON f.ville_id = v.id
JOIN provinces p ON v.province_id = p.id;
```

## 11.2. Fournisseur et catégories

```sql
SELECT f.id, f.nom, c.libelle
FROM fournisseurs f
JOIN categorie_fournisseurs cf
    ON cf.fournisseurs_id = f.id
JOIN categories c
    ON c.id = cf.categorie_id;
```

## 11.3. Demande et produits

```sql
SELECT da.id, dd.id, p.libelle, dd.quantite
FROM demandes_achat da
JOIN details_demande_achat dd
    ON dd.id_demande_achat = da.id
JOIN produits p
    ON p.id = dd.id_produit
WHERE da.id = :demandeId;
```

## 11.4. Demande et critères

```sql
SELECT dd.id, c.libelle, dac.valeur
FROM details_demande_achat dd
JOIN demande_achat_criteres dac
    ON dac.id_detail_demande_achat = dd.id
JOIN criteres c
    ON c.id = dac.id_critere
WHERE dd.id_demande_achat = :demandeId;
```

## 11.5. Fournisseurs sollicités

```sql
SELECT fd.*, f.nom
FROM fournisseur_demandes fd
JOIN fournisseurs f
    ON f.id = fd.id_fournisseur
WHERE fd.id_demande_achat = :demandeId;
```

## 11.6. Réponses des fournisseurs

```sql
SELECT fd.id, f.nom, fr.id, fr.statut
FROM fournisseur_demandes fd
JOIN fournisseurs f
    ON f.id = fd.id_fournisseur
LEFT JOIN fournisseur_reponses fr
    ON fr.id_fournisseur_demande = fd.id
WHERE fd.id_demande_achat = :demandeId;
```

## 11.7. Critères proposés

```sql
SELECT
    fd.id_fournisseur,
    dfr.id_detail_demande_achat,
    c.libelle,
    frc.valeur
FROM fournisseur_demandes fd
JOIN fournisseur_reponses fr
    ON fr.id_fournisseur_demande = fd.id
JOIN details_fournisseur_reponse dfr
    ON dfr.id_fournisseur_reponse = fr.id
JOIN fournisseur_reponse_criteres frc
    ON frc.id_detail_fournisseur_reponse = dfr.id
JOIN criteres c
    ON c.id = frc.id_critere
WHERE fd.id_demande_achat = :demandeId;
```

Ces requêtes sont des modèles de lecture. Les noms des propriétés et les jointures JPQL devront correspondre exactement aux entités JPA.

---

# 12. Décisions techniques transversales

## 12.1. Gestion des relations JPA

- [ ] Utiliser `FetchType.LAZY` par défaut.
- [x] Utiliser `JOIN FETCH` pour les lectures qui nécessitent les relations.
- [ ] Éviter `FetchType.EAGER` partout.
- [x] Utiliser `DISTINCT` avec les collections récupérées par jointure.
- [ ] Éviter les boucles infinies JSON liées aux relations bidirectionnelles.
- [ ] Utiliser des DTO pour les réponses HTTP.
- [x] Définir correctement les côtés propriétaires des relations.
- [x] Éviter `CascadeType.REMOVE` sur les relations partagées Many-to-Many.
- [x] Ne pas supprimer automatiquement les catégories lorsqu'un fournisseur est supprimé.

## 12.2. Gestion des transactions

- [x] Utiliser `@Transactional` sur les opérations métier.
- [x] Utiliser `@Transactional(readOnly = true)` pour les lectures.
- [x] Gérer les opérations CRUD dans une transaction.
- [x] Garder la comparaison cohérente pendant la récupération des données.
- [x] Éviter de charger les relations LAZY en dehors de la transaction.

## 12.3. Gestion des valeurs numériques

- [x] Utiliser `BigDecimal` pour les prix.
- [x] Utiliser des entiers pour les délais en jours.
- [x] Utiliser `Double` ou `BigDecimal` pour les scores selon la précision choisie.
- [x] Arrondir les scores à deux décimales pour l'affichage.
- [x] Éviter les divisions par zéro.

## 12.4. Gestion des critères dynamiques

- [ ] Identifier les critères par identifiant stable plutôt que par texte libre.
- [x] Centraliser la correspondance entre les critères et leur rôle métier.
- [x] Normaliser les valeurs avant comparaison.
- [x] Convertir les prix et délais en types numériques.
- [x] Comparer les textes selon des règles précises.
- [ ] Distinguer les critères obligatoires des critères facultatifs.
- [x] Ne pas interpréter automatiquement une valeur inconnue.

## 12.5. Gestion des performances

- [x] Éviter le problème N+1.
- [x] Regrouper les lectures par demande.
- [x] Éviter une requête par fournisseur et par ligne.
- [x] Précharger les données utiles.
- [x] Utiliser des projections pour les grandes listes.
- [x] Paginer les listes de fournisseurs.
- [x] Ne pas paginer directement une requête avec plusieurs collections FETCH.

---

# 13. Tests

## 13.1. Tests Entity

- [x] Vérifier le mapping de chaque table.
- [x] Vérifier les colonnes.
- [ ] Vérifier les clés étrangères.
- [ ] Vérifier les relations Many-to-Many.
- [ ] Vérifier les relations bidirectionnelles.

## 13.2. Tests Repository

- [x] Récupérer les fournisseurs.
- [x] Récupérer les villes et provinces.
- [x] Récupérer les catégories.
- [x] Récupérer les lignes de demande.
- [x] Récupérer les critères demandés.
- [x] Récupérer les fournisseurs sollicités.
- [x] Récupérer les réponses.
- [x] Récupérer les critères proposés.

## 13.3. Tests CRUD

- [ ] Création.
- [ ] Modification.
- [ ] Suppression.
- [ ] Recherche.
- [ ] Filtrage.
- [ ] Association des catégories.
- [ ] Validation de l'email.
- [ ] Gestion des fournisseurs référencés.

## 13.4. Tests du scoring

- [x] Prix minimum.
- [x] Prix maximum.
- [ ] Prix absent.
- [x] Même ville.
- [ ] Même province.
- [x] Province différente.
- [x] Délai respecté.
- [ ] Délai dépassé.
- [x] Spécialité correspondante.
- [ ] Spécialité non correspondante.
- [x] Plusieurs produits.
- [x] Offre complète.
- [x] Offre partielle.
- [x] Fournisseur bloqué.
- [ ] Réponse rejetée.
- [ ] Égalité des scores.
- [x] Classement final.

## 13.5. Tests d'intégration

- [x] Tester une demande complète.
- [ ] Tester une demande sans fournisseur.
- [ ] Tester une demande sans réponse.
- [x] Tester plusieurs fournisseurs.
- [x] Tester plusieurs produits.
- [x] Vérifier les scores.
- [x] Vérifier les justifications.
- [x] Vérifier l'affichage Thymeleaf.

---

# 14. Point de jonction avec la Personne 3

La méthode publique doit rester stable :

```java
public List<FournisseurScoreDTO> evaluerFournisseurs(
    DemandeAchat demande
);
```

La Personne 3 doit pouvoir l'utiliser par injection :

```java
@Autowired
private FournisseurCritereService fournisseurCritereService;
```

Puis :

```java
List<FournisseurScoreDTO> resultats =
    fournisseurCritereService.evaluerFournisseurs(demande);
```

Contrat d'intégration :

- [x] Accepter une entité `DemandeAchat`.
- [x] Vérifier que la demande existe.
- [x] Retourner une liste triée.
- [x] Retourner des DTO indépendants des calculs internes.
- [ ] Documenter les règles de calcul.
- [ ] Documenter les cas sans résultat.
- [ ] Documenter la gestion des erreurs.
- [x] Ne pas imposer à la Personne 3 de connaître les repositories internes.

---

# 15. Structure finale recommandée

```text
src/main/java/com/gestion/
│
├── model/
│   ├── Fournisseur.java
│   ├── Ville.java
│   ├── Province.java
│   ├── Categorie.java
│   ├── Departement.java
│   ├── DemandeAchat.java
│   ├── DetailsDemandeAchat.java
│   ├── Critere.java
│   ├── DemandeAchatCritere.java
│   ├── FournisseurDemande.java
│   ├── DetailsFournisseurDemande.java
│   ├── FournisseurReponse.java
│   ├── DetailsFournisseurReponse.java
│   └── FournisseurReponseCritere.java
│
├── repository/
│   ├── FournisseurRepository.java
│   ├── VilleRepository.java
│   ├── ProvinceRepository.java
│   ├── CategorieRepository.java
│   ├── DemandeAchatRepository.java
│   ├── DetailsDemandeAchatRepository.java
│   ├── DemandeAchatCritereRepository.java
│   ├── FournisseurDemandeRepository.java
│   ├── FournisseurReponseRepository.java
│   ├── DetailsFournisseurReponseRepository.java
│   └── FournisseurReponseCritereRepository.java
│
├── service/
│   ├── FournisseurService.java
│   └── FournisseurCritereService.java
│
├── dto/
│   ├── FournisseurFormDTO.java
│   ├── FournisseurScoreDTO.java
│   ├── FournisseurComparaisonDTO.java
│   └── CritereComparaisonDTO.java
│
├── controller/
│   └── FournisseurController.java
│
└── exception/
    ├── FournisseurNotFoundException.java
    ├── DemandeAchatNotFoundException.java
    └── GlobalExceptionHandler.java
```

```text
src/main/resources/templates/
└── fournisseurs/
    ├── list.html
    ├── form.html
    ├── detail.html
    └── fragments/
        └── comparaison.html
```

Les entités déjà présentes doivent être réutilisées : cette arborescence ne signifie pas qu'il faut créer une deuxième version de chaque classe.

---

# 16. Ordre définitif de réalisation

| N° | Tâche | Priorité |
|---:|---|---|
| 1 | Examiner les entités existantes | Critique |
| 2 | Vérifier les mappings JPA | Critique |
| 3 | Corriger uniquement les mappings Java si nécessaire | Critique |
| 4 | Développer FournisseurRepository | Haute |
| 5 | Développer les repositories de localisation et catégories | Haute |
| 6 | Développer FournisseurService | Haute |
| 7 | Tester le CRUD | Haute |
| 8 | Développer les repositories des demandes et réponses | Critique |
| 9 | Créer les DTO | Haute |
| 10 | Développer FournisseurCritereService | Critique |
| 11 | Implémenter le calcul du prix | Critique |
| 12 | Implémenter le calcul de proximité | Critique |
| 13 | Implémenter le calcul du délai | Critique |
| 14 | Implémenter le calcul de spécialité | Critique |
| 15 | Implémenter le score global | Critique |
| 16 | Implémenter le classement | Haute |
| 17 | Développer FournisseurController | Haute |
| 18 | Développer les pages Thymeleaf | Moyenne |
| 19 | Développer le tableau de comparaison | Haute |
| 20 | Effectuer les tests d'intégration | Critique |
| 21 | Intégrer avec la Personne 3 | Critique |

---

# 17. Critères de réussite du module

Le travail sera terminé lorsque :

- [x] Le CRUD fonctionne.
- [x] Les fournisseurs possèdent leurs catégories.
- [x] Les villes et provinces sont correctement récupérées.
- [x] Les filtres fonctionnent.
- [x] Les demandes d'achat sont correctement récupérées.
- [x] Les critères demandés sont récupérés.
- [x] Les réponses fournisseurs sont correctement récupérées.
- [x] Les prix sont comparés.
- [x] Les délais sont comparés.
- [x] Les conditions de paiement sont évaluées.
- [x] Les spécialités sont comparées.
- [x] La proximité est calculée.
- [x] Le score global est calculé.
- [x] Le classement est correct.
- [x] Les justifications sont affichées.
- [x] Les vues Thymeleaf fonctionnent.
- [x] La Personne 3 peut appeler la méthode publique.
- [x] La base de données n'a subi aucune modification.
- [x] Aucune table supplémentaire n'a été créée.

**Livrable final :** un module Spring Boot complet de gestion des fournisseurs, capable d'exploiter les demandes et les réponses existantes pour comparer les offres et aider à sélectionner le fournisseur le plus adapté.

---

## Règle finale du projet

La base de données constitue la source de vérité.

Le développement Java doit s'adapter à sa conception existante, et non l'inverse.

Toutes les nouvelles fonctionnalités doivent être réalisées à partir des 26 tables existantes, de leurs relations et de leurs données.

Point de vigilance avant de coder : ta conception permet bien de faire cette comparaison, mais trois éléments doivent être vérifiés dans le projet réel :
- Les identifiants des critères Prix, Délai et Conditions de paiement.
- La manière dont les prix sont enregistrés dans les réponses (les valeurs de VARCHAR(255) devront être converties proprement).
- Les statuts et règles exactes d'éligibilité des fournisseurs et de leurs réponses.