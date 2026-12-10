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

- [ ] Conserver intégralement les 26 tables existantes.
- [ ] Ne modifier aucune table.
- [ ] Ne modifier aucune colonne.
- [ ] Ne modifier aucune clé primaire ou étrangère.
- [ ] Ne créer aucune table supplémentaire.
- [ ] Ne créer aucune relation SQL supplémentaire.
- [ ] Réutiliser les tables intermédiaires existantes.
- [ ] Respecter les relations Many-to-Many.
- [ ] Respecter les relations One-to-Many et Many-to-One.
- [ ] Utiliser les données existantes pour réaliser les calculs.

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

- [ ] Aucun calcul métier dans le Controller.
- [ ] Aucune requête SQL dans le Controller.
- [ ] Aucun calcul de score dans Thymeleaf.
- [ ] Les repositories sont responsables de l'accès aux données.
- [ ] Les services sont responsables des règles métier.
- [ ] Les DTO sont responsables du transfert des résultats.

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

- [ ] Utiliser `id` comme identifiant technique.
- [ ] Utiliser `email` comme identifiant métier unique.
- [ ] Utiliser `statutRisque` pour distinguer NORMAL, A_RISQUE et BLOQUE.
- [ ] Ne pas inventer un champ `actif` dans Fournisseur.
- [ ] Considérer un fournisseur BLOQUE comme non éligible.
- [ ] Définir les règles applicables aux fournisseurs A_RISQUE.
- [ ] Utiliser `dateCreation` comme date d'enregistrement.
- [ ] Utiliser `ville_id` pour la localisation.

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
- [ ] Ne pas créer une nouvelle table de liaison.
- [ ] Ne pas créer une entité intermédiaire inutile.
- [ ] Utiliser les catégories pour évaluer les spécialités des fournisseurs.

## 3.3. Gestion des délais et conditions de paiement

Ne pas ajouter ces informations dans `fournisseurs`.

Utiliser les tables :

- `criteres`
- `demande_achat_criteres`
- `fournisseur_reponse_criteres`

Décisions :

- [ ] Identifier le critère Délai.
- [ ] Identifier le critère Conditions de paiement.
- [ ] Identifier le critère Garantie, si utilisé.
- [ ] Récupérer les valeurs demandées.
- [ ] Récupérer les valeurs proposées.
- [ ] Comparer les deux valeurs.
- [ ] Traiter les critères facultatifs et obligatoires séparément.

**Important :** définir des libellés normalisés ou des identifiants de critères stables. Ne pas dépendre de plusieurs variantes orthographiques d'un même libellé.

## 3.4. Gestion des prix

Les prix proposés doivent être récupérés dans :

```text
fournisseur_reponse_criteres
```

Le prix de référence peut être utilisé lorsqu'il est réellement disponible dans les données du projet.

Décisions :

- [ ] Identifier le critère Prix.
- [ ] Utiliser les prix proposés par les fournisseurs.
- [ ] Convertir les prix en `BigDecimal`.
- [ ] Ne pas utiliser `Double` pour les calculs monétaires.
- [ ] Vérifier que les prix sont strictement positifs.
- [ ] Comparer les prix pour un même produit.
- [ ] Prendre en compte les quantités demandées.
- [ ] Traiter les prix absents comme des données manquantes.
- [ ] Ne pas inventer `Produit.prixAchat`.
- [ ] Ne pas inventer un coût unitaire dans `DetailsMouvement`.

## 3.5. Gestion des fournisseurs comparés

Décision :

- [ ] Comparer uniquement les fournisseurs sollicités pour la demande, via `fournisseur_demandes`.
- [ ] Ne pas considérer automatiquement tous les fournisseurs de la base.
- [ ] Identifier les fournisseurs ayant répondu.
- [ ] Exclure les réponses annulées ou rejetées selon les règles métier.
- [ ] Distinguer les réponses reçues des réponses incomplètes.
- [ ] Signaler les fournisseurs qui n'ont pas répondu.

---

# 4. Couche Entity — Modélisation JPA

Dossier : `entity/`

Vérifier d'abord les entités déjà existantes avant de créer de nouvelles classes.

## 4.1. Fournisseur

Fichier : `Fournisseur.java`

- [ ] Mapper `fournisseurs`.
- [ ] Déclarer les attributs correspondant exactement aux colonnes.
- [ ] Déclarer `@ManyToOne` vers `Ville`.
- [ ] Déclarer `@ManyToMany` vers `Categorie`.
- [ ] Définir la table intermédiaire `categorie_fournisseurs`.
- [ ] Mapper `statut_risque` correctement.
- [ ] Mapper `date_creation`.
- [ ] Ajouter les constructeurs, getters et setters.
- [ ] Ajouter les validations nécessaires.

## 4.2. Ville et Province

Fichiers :

- `Ville.java`
- `Province.java`

Ville :

- [ ] Mapper `villes`.
- [ ] Déclarer `@ManyToOne` vers Province.
- [ ] Déclarer éventuellement `@OneToMany` vers Fournisseur.
- [ ] Déclarer éventuellement `@OneToMany` vers Departement.

Province :

- [ ] Mapper `provinces`.
- [ ] Déclarer `@OneToMany` vers Ville.

## 4.3. Categorie

Fichier : `Categorie.java`

- [ ] Mapper `categories`.
- [ ] Déclarer les attributs existants.
- [ ] Déclarer `@ManyToMany(mappedBy = "categories")`.
- [ ] Vérifier le nom de la propriété propriétaire de la relation.

## 4.4. Departement

Fichier : `Departement.java`

- [ ] Mapper `departements`.
- [ ] Déclarer `@ManyToOne` vers Ville.
- [ ] Déclarer `@ManyToOne` vers Employe pour le manager.

## 4.5. DemandeAchat

Fichier : `DemandeAchat.java`

- [ ] Mapper `demandes_achat`.
- [ ] Déclarer `@ManyToOne` vers Departement.
- [ ] Déclarer `@ManyToOne` vers Utilisateur.
- [ ] Déclarer `@OneToMany` vers DetailsDemandeAchat.

## 4.6. DetailsDemandeAchat

Fichier : `DetailsDemandeAchat.java`

- [ ] Mapper `details_demande_achat`.
- [ ] Déclarer `@ManyToOne` vers DemandeAchat.
- [ ] Déclarer `@ManyToOne` vers Produit.
- [ ] Déclarer `@OneToMany` vers DemandeAchatCritere.
- [ ] Déclarer les relations avec les détails de réponse fournisseur.

## 4.7. Critere et DemandeAchatCritere

Fichiers :

- `Critere.java`
- `DemandeAchatCritere.java`

Critere :

- [ ] Mapper `criteres`.
- [ ] Déclarer `id` et `libelle`.

DemandeAchatCritere :

- [ ] Mapper `demande_achat_criteres`.
- [ ] Déclarer `@ManyToOne` vers DetailsDemandeAchat.
- [ ] Déclarer `@ManyToOne` vers Critere.
- [ ] Déclarer `valeur`.

## 4.8. FournisseurDemande

Fichier : `FournisseurDemande.java`

- [ ] Mapper `fournisseur_demandes`.
- [ ] Déclarer `@ManyToOne` vers DemandeAchat.
- [ ] Déclarer `@ManyToOne` vers Fournisseur.
- [ ] Déclarer `@OneToMany` vers DetailsFournisseurDemande.
- [ ] Déclarer `@OneToOne` vers FournisseurReponse.

## 4.9. DetailsFournisseurDemande

Fichier : `DetailsFournisseurDemande.java`

- [ ] Mapper `details_fournisseur_demande`.
- [ ] Déclarer `@ManyToOne` vers FournisseurDemande.
- [ ] Déclarer `@ManyToOne` vers DetailsDemandeAchat.
- [ ] Déclarer `statut`.

## 4.10. FournisseurReponse

Fichier : `FournisseurReponse.java`

- [ ] Mapper `fournisseur_reponses`.
- [ ] Déclarer `@OneToOne` vers FournisseurDemande.
- [ ] Déclarer `@OneToMany` vers DetailsFournisseurReponse.
- [ ] Déclarer `dateReponse`.
- [ ] Déclarer `statut`.
- [ ] Déclarer `pathDocument`.

## 4.11. DetailsFournisseurReponse

Fichier : `DetailsFournisseurReponse.java`

- [ ] Mapper `details_fournisseur_reponse`.
- [ ] Déclarer `@ManyToOne` vers FournisseurReponse.
- [ ] Déclarer `@ManyToOne` vers DetailsDemandeAchat.
- [ ] Déclarer `@OneToMany` vers FournisseurReponseCritere.
- [ ] Déclarer `statut`.

## 4.12. FournisseurReponseCritere

Fichier : `FournisseurReponseCritere.java`

- [ ] Mapper `fournisseur_reponse_criteres`.
- [ ] Déclarer `@ManyToOne` vers DetailsFournisseurReponse.
- [ ] Déclarer `@ManyToOne` vers Critere.
- [ ] Déclarer `valeur`.

## 4.13. Produit et mouvements

- [ ] Vérifier `Produit.java`.
- [ ] Vérifier `Mouvement.java`.
- [ ] Vérifier `DetailsMouvement.java`.
- [ ] Vérifier leurs relations avec les catégories.
- [ ] Vérifier les données réellement disponibles pour les historiques de prix.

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

- [ ] Récupérer les fournisseurs avec leurs catégories.
- [ ] Récupérer un fournisseur par identifiant avec ses catégories.
- [ ] Rechercher les fournisseurs par ville.
- [ ] Rechercher les fournisseurs par catégorie.
- [ ] Rechercher les fournisseurs par statut de risque.

Attention : éviter les jointures simultanées de plusieurs collections `List` en FETCH. Utiliser des requêtes dédiées ou des projections pour éviter les problèmes de pagination et de duplication.

## 5.2. VilleRepository

- [ ] `findAll()`
- [ ] `findById(...)`
- [ ] Rechercher les villes par province.
- [ ] Récupérer une ville avec sa province.

## 5.3. ProvinceRepository

- [ ] `findAll()`
- [ ] `findById(...)`

## 5.4. CategorieRepository

- [ ] `findAll()`
- [ ] `findById(...)`
- [ ] Rechercher les catégories actives.
- [ ] Rechercher les catégories par libellé.

## 5.5. DemandeAchatRepository

- [ ] Récupérer une demande par identifiant.
- [ ] Récupérer une demande avec son département.
- [ ] Récupérer son département avec sa ville.
- [ ] Récupérer la province de la ville.
- [ ] Récupérer les lignes de la demande.
- [ ] Récupérer les produits des lignes.
- [ ] Récupérer les catégories des produits.

## 5.6. DetailsDemandeAchatRepository

- [ ] Récupérer les lignes d'une demande.
- [ ] Récupérer les produits concernés.
- [ ] Récupérer les quantités.
- [ ] Récupérer les critères de chaque ligne.

## 5.7. DemandeAchatCritereRepository

- [ ] Récupérer les critères d'une ligne.
- [ ] Rechercher un critère par identifiant.
- [ ] Rechercher les valeurs demandées.
- [ ] Rechercher les critères par libellé normalisé selon les règles du projet.

## 5.8. FournisseurDemandeRepository

- [ ] Récupérer les fournisseurs sollicités pour une demande.
- [ ] Récupérer les demandes d'un fournisseur.
- [ ] Récupérer les demandes selon leur statut.
- [ ] Récupérer les fournisseurs ayant répondu.
- [ ] Récupérer les fournisseurs sans réponse.

## 5.9. FournisseurReponseRepository

- [ ] Récupérer les réponses d'une demande.
- [ ] Récupérer les réponses d'un fournisseur.
- [ ] Récupérer une réponse par identifiant.
- [ ] Récupérer les réponses reçues.
- [ ] Récupérer les réponses retenues.
- [ ] Récupérer les réponses rejetées.

## 5.10. DetailsFournisseurReponseRepository

- [ ] Récupérer les lignes d'une réponse.
- [ ] Récupérer les produits proposés.
- [ ] Récupérer les critères proposés.
- [ ] Récupérer les statuts des lignes.

## 5.11. FournisseurReponseCritereRepository

- [ ] Récupérer les critères d'une ligne de réponse.
- [ ] Récupérer les valeurs proposées.
- [ ] Rechercher le prix proposé.
- [ ] Rechercher le délai proposé.
- [ ] Rechercher les conditions de paiement.
- [ ] Récupérer les critères selon leur identifiant.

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

- [ ] Associer plusieurs catégories.
- [ ] Remplacer les catégories d'un fournisseur.
- [ ] Retirer une catégorie.
- [ ] Vérifier l'existence des catégories.
- [ ] Éviter les doublons.
- [ ] Enregistrer les associations dans `categorie_fournisseurs`.

### Validations

- [ ] Vérifier le nom.
- [ ] Vérifier le format de l'email.
- [ ] Vérifier l'unicité de l'email.
- [ ] Vérifier l'existence de la ville.
- [ ] Vérifier les catégories.
- [ ] Vérifier le statut de risque.
- [ ] Empêcher les suppressions incompatibles avec les clés étrangères existantes.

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

- [ ] Vérifier la demande.
- [ ] Récupérer son département.
- [ ] Récupérer sa ville et sa province.
- [ ] Récupérer toutes les lignes.
- [ ] Récupérer les produits.
- [ ] Récupérer les catégories.
- [ ] Récupérer les critères demandés.
- [ ] Récupérer les fournisseurs sollicités.
- [ ] Récupérer leurs réponses.
- [ ] Récupérer les critères proposés.

## 7.3. Étape 2 — Éligibilité

- [ ] Exclure les fournisseurs BLOQUE.
- [ ] Définir la règle applicable aux fournisseurs A_RISQUE.
- [ ] Vérifier que la réponse est reçue.
- [ ] Exclure les réponses rejetées ou annulées.
- [ ] Vérifier les lignes proposées.
- [ ] Identifier les réponses incomplètes.
- [ ] Identifier les offres partielles.

Ne pas confondre absence de réponse, réponse incomplète et réponse non conforme.

## 7.4. Étape 3 — Score Prix (Mora)

- [ ] Identifier le critère Prix.
- [ ] Récupérer le prix proposé pour chaque produit.
- [ ] Comparer uniquement les offres portant sur le même produit.
- [ ] Multiplier le prix unitaire par la quantité demandée.
- [ ] Calculer le montant total.
- [ ] Identifier le prix minimum.
- [ ] Calculer le score.

Formule :

```text
ScorePrix =
(PrixMinimum / PrixFournisseur) * 100
```

Utiliser `BigDecimal` pour les montants.

Décisions :

- [ ] Ne jamais remplacer un prix absent par zéro.
- [ ] Ne pas comparer les prix de produits différents.
- [ ] Définir la gestion des frais supplémentaires si ces informations sont disponibles.
- [ ] Définir la gestion des offres partielles.
- [ ] Ne pas considérer une offre incomplète comme automatiquement moins chère.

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

- [ ] Récupérer la localisation du demandeur.
- [ ] Récupérer la localisation du fournisseur.
- [ ] Comparer les identifiants des villes.
- [ ] Comparer les identifiants des provinces.
- [ ] Gérer les localisations manquantes.

## 7.6. Étape 5 — Score Délai

- [ ] Identifier le critère Délai.
- [ ] Récupérer la valeur demandée.
- [ ] Récupérer la valeur proposée.
- [ ] Convertir les valeurs en jours.
- [ ] Vérifier la conformité au délai maximum.
- [ ] Favoriser les délais courts.
- [ ] Calculer un score de 0 à 100.

Exemple de formule possible :

```text
ScoreDelai =
(DélaiMinimum / DélaiFournisseur) * 100
```

Si le délai proposé dépasse le délai maximum exigé, signaler la non-conformité. Ne pas laisser un excellent score sur les autres critères masquer une exigence obligatoire non respectée.

## 7.7. Étape 6 — Score Spécialité

- [ ] Récupérer les catégories des produits demandés.
- [ ] Récupérer les catégories du fournisseur.
- [ ] Comparer les identifiants des catégories.
- [ ] Identifier les correspondances.
- [ ] Calculer le taux de correspondance.

Formule possible :

```text
ScoreSpecialite =
(Nombre de produits correspondants
 / Nombre de produits demandés) * 100
```

## 7.8. Étape 7 — Autres critères métier

- [ ] Comparer les conditions de paiement.
- [ ] Comparer les garanties.
- [ ] Comparer les autres critères présents dans `criteres`.
- [ ] Distinguer les critères obligatoires des critères facultatifs.
- [ ] Ajouter les résultats dans la justification.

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

- [ ] Calculer chaque score.
- [ ] Vérifier les données manquantes.
- [ ] Appliquer les règles de conformité.
- [ ] Agréger les résultats de toutes les lignes.
- [ ] Pondérer les résultats par les quantités ou les montants selon la règle retenue.
- [ ] Trier par score décroissant.
- [ ] Départager les égalités selon des règles explicites.

## 7.10. Étape 9 — Justifications

- [ ] Expliquer les avantages du fournisseur.
- [ ] Afficher son prix total.
- [ ] Afficher sa proximité.
- [ ] Afficher son délai.
- [ ] Afficher sa spécialité.
- [ ] Signaler les critères non respectés.
- [ ] Signaler les valeurs manquantes.
- [ ] Expliquer pourquoi un fournisseur est mieux classé.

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

- [ ] Récupérer les paramètres.
- [ ] Valider les formulaires.
- [ ] Appeler les services.
- [ ] Ajouter les données au Model.
- [ ] Retourner les vues.
- [ ] Gérer les redirections.
- [ ] Afficher les messages de confirmation.
- [ ] Gérer les erreurs.

---

# 10. Couche Thymeleaf

Dossier : `templates/fournisseurs/`

## 10.1. list.html

- [ ] Tableau des fournisseurs.
- [ ] Nom.
- [ ] Email.
- [ ] Téléphone.
- [ ] Ville.
- [ ] Province.
- [ ] Catégories.
- [ ] Statut de risque.
- [ ] Bouton Ajouter.
- [ ] Bouton Modifier.
- [ ] Bouton Supprimer.
- [ ] Recherche.
- [ ] Filtres.
- [ ] Pagination.

## 10.2. form.html

- [ ] Champ nom.
- [ ] Champ email.
- [ ] Champ téléphone.
- [ ] Champ adresse.
- [ ] Sélection de ville.
- [ ] Sélection multiple des catégories.
- [ ] Sélection du statut de risque.
- [ ] Validation.
- [ ] Affichage des erreurs.
- [ ] Réutilisation pour création et modification.

## 10.3. detail.html

- [ ] Affichage des informations du fournisseur.
- [ ] Affichage de sa localisation.
- [ ] Affichage des catégories.
- [ ] Affichage de son statut de risque.
- [ ] Affichage de ses demandes associées si nécessaire.

## 10.4. fragments/comparaison.html

- [ ] Tableau de comparaison.
- [ ] Classement.
- [ ] Score Prix.
- [ ] Score Proximité.
- [ ] Score Délai.
- [ ] Score Spécialité.
- [ ] Score global.
- [ ] Montant total.
- [ ] Conformité.
- [ ] Offre complète ou partielle.
- [ ] Justification.
- [ ] Avertissements.
- [ ] Mise en évidence du meilleur fournisseur.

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
- [ ] Utiliser `JOIN FETCH` pour les lectures qui nécessitent les relations.
- [ ] Éviter `FetchType.EAGER` partout.
- [ ] Utiliser `DISTINCT` avec les collections récupérées par jointure.
- [ ] Éviter les boucles infinies JSON liées aux relations bidirectionnelles.
- [ ] Utiliser des DTO pour les réponses HTTP.
- [ ] Définir correctement les côtés propriétaires des relations.
- [ ] Éviter `CascadeType.REMOVE` sur les relations partagées Many-to-Many.
- [ ] Ne pas supprimer automatiquement les catégories lorsqu'un fournisseur est supprimé.

## 12.2. Gestion des transactions

- [ ] Utiliser `@Transactional` sur les opérations métier.
- [ ] Utiliser `@Transactional(readOnly = true)` pour les lectures.
- [ ] Gérer les opérations CRUD dans une transaction.
- [ ] Garder la comparaison cohérente pendant la récupération des données.
- [ ] Éviter de charger les relations LAZY en dehors de la transaction.

## 12.3. Gestion des valeurs numériques

- [ ] Utiliser `BigDecimal` pour les prix.
- [ ] Utiliser des entiers pour les délais en jours.
- [ ] Utiliser `Double` ou `BigDecimal` pour les scores selon la précision choisie.
- [ ] Arrondir les scores à deux décimales pour l'affichage.
- [ ] Éviter les divisions par zéro.

## 12.4. Gestion des critères dynamiques

- [ ] Identifier les critères par identifiant stable plutôt que par texte libre.
- [ ] Centraliser la correspondance entre les critères et leur rôle métier.
- [ ] Normaliser les valeurs avant comparaison.
- [ ] Convertir les prix et délais en types numériques.
- [ ] Comparer les textes selon des règles précises.
- [ ] Distinguer les critères obligatoires des critères facultatifs.
- [ ] Ne pas interpréter automatiquement une valeur inconnue.

## 12.5. Gestion des performances

- [ ] Éviter le problème N+1.
- [ ] Regrouper les lectures par demande.
- [ ] Éviter une requête par fournisseur et par ligne.
- [ ] Précharger les données utiles.
- [ ] Utiliser des projections pour les grandes listes.
- [ ] Paginer les listes de fournisseurs.
- [ ] Ne pas paginer directement une requête avec plusieurs collections FETCH.

---

# 13. Tests

## 13.1. Tests Entity

- [ ] Vérifier le mapping de chaque table.
- [ ] Vérifier les colonnes.
- [ ] Vérifier les clés étrangères.
- [ ] Vérifier les relations Many-to-Many.
- [ ] Vérifier les relations bidirectionnelles.

## 13.2. Tests Repository

- [ ] Récupérer les fournisseurs.
- [ ] Récupérer les villes et provinces.
- [ ] Récupérer les catégories.
- [ ] Récupérer les lignes de demande.
- [ ] Récupérer les critères demandés.
- [ ] Récupérer les fournisseurs sollicités.
- [ ] Récupérer les réponses.
- [ ] Récupérer les critères proposés.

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

- [ ] Prix minimum.
- [ ] Prix maximum.
- [ ] Prix absent.
- [ ] Même ville.
- [ ] Même province.
- [ ] Province différente.
- [ ] Délai respecté.
- [ ] Délai dépassé.
- [ ] Spécialité correspondante.
- [ ] Spécialité non correspondante.
- [ ] Plusieurs produits.
- [ ] Offre complète.
- [ ] Offre partielle.
- [ ] Fournisseur bloqué.
- [ ] Réponse rejetée.
- [ ] Égalité des scores.
- [ ] Classement final.

## 13.5. Tests d'intégration

- [ ] Tester une demande complète.
- [ ] Tester une demande sans fournisseur.
- [ ] Tester une demande sans réponse.
- [ ] Tester plusieurs fournisseurs.
- [ ] Tester plusieurs produits.
- [ ] Vérifier les scores.
- [ ] Vérifier les justifications.
- [ ] Vérifier l'affichage Thymeleaf.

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

- [ ] Accepter une entité `DemandeAchat`.
- [ ] Vérifier que la demande existe.
- [ ] Retourner une liste triée.
- [ ] Retourner des DTO indépendants des calculs internes.
- [ ] Documenter les règles de calcul.
- [ ] Documenter les cas sans résultat.
- [ ] Documenter la gestion des erreurs.
- [ ] Ne pas imposer à la Personne 3 de connaître les repositories internes.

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

- [ ] Le CRUD fonctionne.
- [ ] Les fournisseurs possèdent leurs catégories.
- [ ] Les villes et provinces sont correctement récupérées.
- [ ] Les filtres fonctionnent.
- [ ] Les demandes d'achat sont correctement récupérées.
- [ ] Les critères demandés sont récupérés.
- [ ] Les réponses fournisseurs sont correctement récupérées.
- [ ] Les prix sont comparés.
- [ ] Les délais sont comparés.
- [ ] Les conditions de paiement sont évaluées.
- [ ] Les spécialités sont comparées.
- [ ] La proximité est calculée.
- [ ] Le score global est calculé.
- [ ] Le classement est correct.
- [ ] Les justifications sont affichées.
- [ ] Les vues Thymeleaf fonctionnent.
- [ ] La Personne 3 peut appeler la méthode publique.
- [ ] La base de données n'a subi aucune modification.
- [ ] Aucune table supplémentaire n'a été créée.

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