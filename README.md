
Voici la répartition équitable des tâches restantes entre les **5 développeurs**, structurée en **To-Do List avec cases à cocher** (`- [ ]`), en tenant compte de ce qui est déjà implémenté dans le dépôt Spring Boot (`Controller`, `Service`, `Repository`, `Model`) et des dépendances entre modules.

---

## Vue d'ensemble de la répartition (5 Développeurs)

| Dev             | Périmètre principal                             | Modules couverts               | Charge & Complexité                                                     |
| --------------- | ------------------------------------------------- | ------------------------------ | ------------------------------------------------------------------------ |
| **Dev 1** | **Automatisations Stock & Alertes**         | Module 3 (fin)                 | Logique métier transverse (triggers, mouvements auto, seuils)           |
| **Dev 2** | **Expressions de Besoins**                  | Module 4                       | CRUD complet + workflow validation Manager -> Stock                      |
| **Dev 3** | **Fournisseurs & Comparateur Proforma**     | Module 5 + Module 6 (partie 2) | Référentiel fournisseurs (*Mora*/*Akaiky*) + algorithme comparatif |
| **Dev 4** | **Achats, Email SMTP & Commandes**          | Module 6 (partie 1 & 3)        | Demandes d'achat, envoi emails (`JavaMailSender`) & Bons de commande   |
| **Dev 5** | **Réception, Litiges (PBM) & Facturation** | Module 7                       | Réception BL, retours/litiges + contrôle 3 voies comptable             |

---

## To-Do List Détaillée par Développeur

### Dev 1 — Module 3 : Finalisation & Automatisations Stock

Base existante : `Stock`, `Mouvement`, `DetailMouvement`, `Historique` déjà créés.

* [ ] **Service d'automatisation des mouvements (`MouvementService` / `StockService`)** :
* [ ] Créer la méthode transactionnelle de mise à jour des quantités dans `stocks` lors de la validation d'un mouvement (`ENTREE` : $+qte$, `SORTIE` : $-qte$).
* [ ] Générer automatiquement une ligne dans `historiques` (avec `ancienne_quantite` et `nouvelle_quantite`) à chaque mouvement validé.
* [ ] **Liaison `Validation Besoin` $\rightarrow$ `Mouvement SORTIE**` :
* [ ] Exposer une méthode de service appelée par le Module 4 (Dev 2) lorsqu'un besoin est validé en stock (`VALIDE_STOCK`) pour créer et valider automatiquement le mouvement de sortie.
* [ ] **Liaison `Bon de Réception Conforme` $\rightarrow$ `Mouvement ENTREE**` :
* [ ] Exposer une méthode de service appelée par le Module 7 (Dev 5) lors de la validation d'une réception pour créer et valider le mouvement d'entrée en stock.
* [ ] **Gestion des alertes de stock minimum** :
* [ ] Ajouter une requête dans `StockRepository` pour récupérer les articles où `quantite <= stock_minimum`.
* [ ] Afficher un badge/bandeau d'alerte sur `/stocks` et sur le tableau de bord du Gestionnaire de Stock.
* [ ] **Vérification des rôles (Checklist Module 3)** :
* [ ] Vérifier les accès et vues `/stocks`, `/mouvements`, `/inventaires` pour les rôles `GESTIONNAIRE_STOCK` et `MANAGER`.

---

### Dev 2 — Module 4 : Expressions de Besoins

Nouveau module à créer de bout en bout (s'interface avec `Departement`, `Produit`, `Utilisateur` et le service Stock de Dev 1).

* [ ] **Couche Modèle & Données** :
* [ ] Vérifier/créer les tables SQL (`besoins`, `details_besoin`) si absentes de `table.sql`.
* [ ] Créer les entités JPA `Besoin` (référence, département, demandeur, date souhaitée, urgence, statut) et `DetailBesoin` (besoin, produit, quantité demandée, quantité accordée).
* [ ] Créer `BesoinRepository` et `DetailBesoinRepository` (avec `JOIN FETCH` pour éviter le `LazyInitializationException`, `spring.jpa.open-in-view=false` étant activé).
* [ ] **Couche Service (`BesoinService`)** :
* [ ] Implémenter la création d'un besoin avec ses lignes de détails.
* [ ] Implémenter le workflow de validation :
* [ ] Étape 1 : Validation/Rejet par le `MANAGER` du département.
* [ ] Étape 2 : Vérification de disponibilité par le `GESTIONNAIRE_STOCK` $\rightarrow$ si disponible : passage à `VALIDE_STOCK` (appel service Dev 1) ; sinon : passage à `A_ACHETER` (déclenchement Module 6).
* [ ] **Contrôleur & Vues Thymeleaf (`/besoins`)** :
* [ ] Créer `BesoinController` (`GET /besoins`, `GET /besoins/new`, `POST /besoins`, actions de validation/rejet).
* [ ] Créer les vues `besoins/list.html`, `besoins/form.html` (ajout dynamique de lignes produits) et `besoins/detail.html`.

---

### Dev 3 — Module 5 & Module 6 (Comparatif) : Fournisseurs & Aide à la Décision

Gère le référentiel fournisseurs et l'algorithme de sélection multicritères.

* [ ] **Module 5 — Entités & Repositories** :
* [ ] Créer les entités `Fournisseur` (nom, contact, email, téléphone, `ville` liée à `villes` pour le critère *Akaiky*, distance en km, conditions de paiement, délai moyen) et `FournisseurProduit` (fournisseur, produit, prix unitaire catalogue pour le critère *Mora*).
* [ ] Créer `FournisseurRepository` et `FournisseurProduitRepository`.
* [ ] **Module 5 — Service, Contrôleur & Vues (`/fournisseurs`)** :
* [ ] Créer `FournisseurService` et `FournisseurController` (CRUD complet + gestion du catalogue prix par fournisseur).
* [ ] Créer les vues `fournisseurs/list.html`, `fournisseurs/form.html` et `fournisseurs/catalogue.html`.
* [ ] **Module 6 (Partie 2) — Comparateur Multicritères (`/proformas/comparatif`)** :
* [ ] Créer `ComparatifService` pour évaluer les offres proformas reçues selon : le prix (*Mora*), la proximité géographique/distance km (*Akaiky*), le délai de livraison et les conditions de paiement.
* [ ] Créer la vue `proformas/comparatif.html` (tableau comparatif mettant en évidence la meilleure offre selon les critères et bouton de sélection du fournisseur gagnant).

---

### Dev 4 — Module 6 : Achats, Proformas (SMTP) & Bons de Commande

Gère le flux d'approvisionnement avant livraison (`spring-boot-starter-mail` déjà configuré dans `pom.xml` et `application.properties`).

* [ ] **Demandes d'Achat (`/demandes-achat`)** :
* [ ] Créer les entités `DemandeAchat` et `DetailDemandeAchat` (consolidation des besoins au statut `A_ACHETER`).
* [ ] Créer `DemandeAchatRepository`, `DemandeAchatService`, `DemandeAchatController` et les vues `demandes-achat/list.html` et `demandes-achat/form.html`.
* [ ] **Proformas & Envoi Email SMTP (`/proformas`)** :
* [ ] Créer les entités `Proforma` et `DetailProforma` (liées à une `DemandeAchat` et un `Fournisseur`).
* [ ] Créer `EmailService` utilisant `JavaMailSender` (`@Async` déjà activé sur `SiApplication`) pour envoyer les demandes de devis par email aux fournisseurs.
* [ ] Créer `ProformaController` et les vues `proformas/list.html` et `proformas/form.html` (saisie des prix et délais reçus des fournisseurs).
* [ ] **Bons de Commande (`/bons-commande`)** :
* [ ] Créer les entités `BonCommande` et `DetailBonCommande` générées à partir du fournisseur retenu sur `/proformas/comparatif`.
* [ ] Créer `BonCommandeService`, `BonCommandeController` et les vues `bons-commande/list.html`, `bons-commande/detail.html` (avec option d'envoi du BC par email / version imprimable).

---

### Dev 5 — Module 7 : Réception, Litiges (PBM) & Facturation (Contrôle 3 Voies)

Gère la clôture du cycle d'achat : livraison, anomalies et comptabilité.

* [ ] **Bons de Réception & Contrôle BL (`/bons-reception`)** :
* [ ] Créer les entités `BonReception` (lié au `BonCommande`, numéro BL papier, date réception, statut `CONFORME` / `PBM`) et `DetailBonReception` (quantité commandée, quantité reçue, observation).
* [ ] Créer `BonReceptionService` et `BonReceptionController` : si conforme, déclencher l'entrée en stock via le service de Dev 1 ; si anomalie, basculer vers la branche `PBM`.
* [ ] Créer les vues `bons-reception/list.html` et `bons-reception/form.html`.
* [ ] **Branche `PBM` — Bons de Retour & Réclamation (`/bons-retour`)** :
* [ ] Créer les entités `BonRetour` et `DetailBonRetour` pour les quantités manquantes ou produits défectueux.
* [ ] Créer `BonRetourController` et les vues `bons-retour/list.html`, `bons-retour/form.html`, avec envoi d'email de réclamation fournisseur (réutilisation de `EmailService` de Dev 4).
* [ ] **Branche `V` — Factures & Contrôle 3 Voies (`/factures`)** :
* [ ] Créer les entités `Facture` et `DetailFacture`.
* [ ] Implémenter dans `FactureService` le **contrôle 3 voies** automatique : vérification de cohérence entre `BonCommande`, `BonReception` (déduction faite des `BonRetour`) et `Facture`.
* [ ] Créer `FactureController` et les vues `factures/list.html` (filtres par fournisseur, statut, date d'échéance + action de validation de paiement `PAYEE`) et `factures/form.html`.

---

## Synchronisation & Règles Techniques Communes (À valider par tous)

* [ ] **Schéma SQL (`table.sql` / `data.sql`)** : Synchroniser toutes les nouvelles tables avant le merge car `spring.jpa.hibernate.ddl-auto=validate` fera échouer le démarrage si une entité ne correspond pas exactement à la base PostgreSQL.
* [ ] **Requêtes JPA** : Toujours utiliser `JOIN FETCH` ou `@EntityGraph` dans les repositories pour les relations affichées dans Thymeleaf (`spring.jpa.open-in-view=false`).
* [ ] **Sécurité & Rôles** : Vérifier chaque écran créé avec la checklist des 6 rôles (`ADMIN`, `RH`, `MANAGER`, `GESTIONNAIRE_STOCK`, `ACHETEUR`, `COMPTABLE`).
