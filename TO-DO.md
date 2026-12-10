Pour implémenter le flux complet **Demande d'Achat $\leftrightarrow$ Lignes de Demande $\leftrightarrow$ Critères Fournisseurs $\leftrightarrow$ Envoi Email aux Fournisseurs** en respectant strictement vos tables existantes (`produits`, `categories`, `stocks`, `mouvements`, `details_mouvements`, `historiques`, `departements`, `utilisateurs`, `employes`, `villes`, `provinces` — plus vos entités `DemandeAchat` et `LigneDemande` / `Fournisseur`) **sans créer de nouvelles tables SQL**, on exploite les mécanismes déjà présents dans votre architecture Spring Boot (`@Async`, `JavaMailSender`, `Historique` avec `JSONB`, `Mouvement` / `DetailsMouvement`, et `Produit.description` ou critères calculés).

---

### 1. Comment faire fonctionner la logique sans aucune nouvelle table

* **DemandeAchat & Lignes de Demande** : s'appuient directement sur `departements` (demandeur), `utilisateurs` (créateur/valideur) et `produits` (articles demandés avec quantité souhaitée).
* **Critères Fournisseurs (Mora / Akaiky / Délai / Fiabilité) sans table supplémentaire** :
* **Proximité (*Akaiky*)** : calculée en mémoire en comparant `fournisseur.ville` (`villes` + `provinces`) avec `departement.villeId`.
* **Prix (*Mora*)** : basé sur le `prixAchat` de `produits` et/ou sur l'historique des entrées réelles (`mouvements` de type `ENTREE` + `details_mouvements`).
* **Traçabilité des consultations & critères retenus** : enregistrée dans votre table `historiques` existante (qui possède déjà `typeAction`, `entiteType`, `entiteId`, `utilisateurId`, `commentaire` et le champ JSON `donneesSupplementaires` pour stocker les scores de critères, la liste des fournisseurs consultés et le statut d'envoi email).
* **Envoi Email aux Fournisseurs** : utilise directement votre `EmailService` (`@Async` + `JavaMailSender` déjà configuré dans `pom.xml` et `application.properties`) à partir du champ `email` de `Fournisseur` et des lignes de la `DemandeAchat`.

---

### 2. Répartition des tâches en parallèle entre 3 personnes

Les 3 développeurs travaillent simultanément sur des couches indépendantes reliées par un contrat de méthodes clair (`DemandeAchatService`, `FournisseurSelectionService`, `EmailService`).

#### Personne 1 — Cœur `DemandeAchat` $\leftrightarrow$ `LignesDemande` & Stock

* **Périmètre** : Gestion du cycle de vie de la demande d'achat et lien avec vos tables `produits`, `stocks`, `departements`, `utilisateurs` et `historiques`.
* **Tâches à réaliser** :
* Créer/finaliser les entités `DemandeAchat` (`reference`, `dateDemande`, `departement`, `utilisateur`, `statut` : `BROUILLON`, `SOUMISE`, `VALIDEE`, `ENVOYEE_FOURNISSEURS`, `CLOTUREE`) et `LigneDemande` (`demandeAchat`, `produit`, `quantiteDemandee`, `prixEstime`, `fournisseurRetenu`).
* Implémenter `DemandeAchatService` (`creerDepuisAlerteStock()`, `ajouterLigne()`, `validerDemande()`, `changerStatut()`) en réutilisant `StockRepository` (`quantite <= stockMinimum`) et `HistoriqueService` pour tracer chaque transition.
* Développer le contrôleur `DemandeAchatController` et les vues Thymeleaf (`demandes-achat/list.html`, `demandes-achat/form.html`, `demandes-achat/detail.html`) avec chargement via `JOIN FETCH` (`spring.jpa.open-in-view=false`).
* **Point de jonction** : Expose `DemandeAchat getDemandeAvecLignes(Long id)` pour les Personnes 2 et 3.





#### Personne 2 — `Fournisseurs` & Moteur de `Critères Fournisseurs`

* **Périmètre** : CRUD des fournisseurs, filtrage par critères métier et aide à la décision sans table de jointure supplémentaire.
* **Tâches à réaliser** :
* Implémenter/compléter l'entité `Fournisseur` (`code`, `nom`, `email`, `telephone`, `adresse`, `ville` $\rightarrow$ `Ville`, `categorie` $\rightarrow$ `Categorie`, `delaiLivraisonJours`, `conditionsPaiement`, `actif`) et son `FournisseurRepository` (requêtes avec `JOIN FETCH f.ville v JOIN FETCH v.province`).
* Développer `FournisseurCritereService` qui prend en entrée une `DemandeAchat` (et ses `LigneDemande`) et retourne une liste triée de `FournisseurScoreDTO` selon les critères :
* **Critère Prix (*Mora*)** : comparaison avec `Produit.prixAchat` et les derniers coûts dans `DetailsMouvement` (`ENTREE`).
* **Critère Proximité (*Akaiky*)** : même `Ville` (score max), même `Province` (score moyen), autre province (score faible) par rapport au `Departement` demandeur.
* **Critère Délai & Spécialité** : correspondance entre `Fournisseur.categorie` et `Produit.categorie`, plus `delaiLivraisonJours`.
* Développer `FournisseurController` et les pages Thymeleaf (`fournisseurs/list.html`, `fournisseurs/form.html`, fragment modal/tableau de comparaison des critères).
* **Point de jonction** : Expose `List<FournisseurScoreDTO> evaluerFournisseurs(DemandeAchat demande)` pour la Personne 3.

#### Personne 3 — Workflow `Envoi aux Fournisseurs` (Email) & Clôture

* **Périmètre** : Sélection finale des fournisseurs sur la demande, génération/envoi des emails de consultation/commande et traçabilité.
* **Tâches à réaliser** :
* Étendre votre `EmailService` existant (`@Async`) avec une méthode dédiée `envoyerDemandeAchatFournisseur(Fournisseur fournisseur, DemandeAchat demande, List<LigneDemande> lignes)` générant un mail HTML propre (tableau des produits, quantités, adresse de livraison du `Departement`, date limite de réponse).
* Implémenter `ConsultationFournisseurService` qui :

1. Récupère la demande (Personne 1) et les scores critères (Personne 2).
2. Permet d'associer un ou plusieurs fournisseurs retenus aux `LigneDemande` (ou à la `DemandeAchat`).
3. Déclenche l'envoi parallèle des emails et enregistre dans `historiques` (`entiteType = "DEMANDE_ACHAT"`, `typeAction = "ENVOI_FOURNISSEUR"`, `donneesSupplementaires` en JSON contenant les IDs fournisseurs, emails envoyés et scores critères).

* Créer l'écran de dispatch (`demandes-achat/envoi-fournisseurs.html`) permettant de cocher les fournisseurs classés par critères, prévisualiser l'email et suivre l'état d'envoi depuis l'historique.

---

### 3. Ordre de synchronisation recommandé (3 jalons courts)

| Jalon                                   | Personne 1 (DemandeAchat)                                                     | Personne 2 (Fournisseurs/Critères)                                              | Personne 3 (Email/Dispatch)                                                         |
| --------------------------------------- | ----------------------------------------------------------------------------- | -------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------- |
| **Jalon 1 (Contrats Java)**       | Définit `DemandeAchat`, `LigneDemande` et `DemandeAchatRepository`     | Définit `Fournisseur` et le DTO `FournisseurScoreDTO`                       | Définit la signature `envoyerDemandeAchatFournisseur(...)` dans `EmailService` |
| **Jalon 2 (Logique métier)**     | CRUD + création depuis alerte `Stock` + validation                         | `FournisseurCritereService` (calcul scores *Mora* / *Akaiky* / *Délai*) | Orchestration envoi multi-fournisseurs + log JSON dans `Historique`               |
| **Jalon 3 (Vues & Intégration)** | Vues liste/détail `DemandeAchat` + bouton « Sélectionner fournisseurs » | Fragment classement critères + CRUD `Fournisseur`                             | Page dispatch email + affichage de l'historique des envois                          |

Souhaitez-vous que je génère le code Java des **interfaces/services de liaison** (`DemandeAchatService`, `FournisseurCritereService`, `EmailService`) pour que les 3 personnes puissent coder immédiatement sans conflit Git ?


---



En nous appuyant sur l'architecture existante de ton projet Spring Boot (notamment `DemandeAchat`, `Utilisateur`, `Role`, `Mouvement`, `Critere`, `Historique` et `Stock`), voici une répartition claire et sans conflit pour passer à **5 développeurs en parallèle**, sachant que **Dev 1 a déjà terminé sa partie**.

---

### Répartition globale de l'équipe (5 développeurs)

| Développeur    | Statut              | Périmètre & Rôle fonctionnel                                                                           | Fichiers / Modules principaux (zéro conflit)                                                 |
| --------------- | ------------------- | --------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------- |
| **Dev 1** | **Terminé**  | Socle `DemandeAchat`, lignes de demande (`LigneDemande`), alertes stock, critères de base            | `DemandeAchat*`, `LigneDemande*`                                                          |
| **Dev 2** | *En cours*        | Dispatch & communication fournisseurs (`FournisseurDemande`, envoi mail proforma, réception réponses) | `FournisseurDemande*`, `FournisseurReponse*`, `EmailService`                            |
| **Dev 3** | *En cours*        | Évaluation des offres fournisseurs & comparaison (sélection/rejet proforma, critères par ligne)        | `DemandeAchatCritere*`, vues `envoi-fournisseurs.html`                                    |
| **Dev 4** | **À lancer** | **Authentification, Rôles & Validation Gestionnaire** (`GESTIONNAIRE`, `ADMIN`, `MANAGER`)   | `AuthController`, `SessionInterceptor`, `Role*`, `Utilisateur*`                       |
| **Dev 5** | **À lancer** | **Flux Gestionnaire DemandeStock, Réception/Livraison & Critères Admin/Manager**                  | `DemandeStockController` (ou extensions), `Mouvement*`, `Stock*`, `CritereController` |

---

### Détail des tâches parallèles pour Dev 4 et Dev 5

#### 1. Dev 4 : Authentification & Validation Gestionnaire (Rôles `ADMIN`, `MANAGER`, `GESTIONNAIRE`)

Sans ajouter de tables, on s'appuie directement sur les tables existantes `roles`, `statuts_utilisateurs` et `utilisateurs` (`login`, `mot_de_passe`, `role_id`, `statut_id`).

* **Authentification (Session HTTP simple) :**
* Créer `AuthController` (`/login`, `/logout`) qui vérifie le `login`, le `motDePasse` et que le `statutId` est actif.
* Stocker l'utilisateur connecté (et son `Role.libelle`) en `HttpSession` (`session.setAttribute("userConnecte", utilisateur)`).
* Ajouter un `HandlerInterceptor` (`AuthInterceptor`) dans une config WebMvc pour protéger les routes sensibles et injecter `userConnecte` dans tous les modèles Thymeleaf (`postHandle`).
* **Validation par le Gestionnaire (`DemandeAchat` / Demande de stock) :**
* Dans `DemandeAchatService`, ajouter les transitions contrôlées par rôle :
* Un **Demandeur / Employé** crée la demande (`BROUILLON` $\rightarrow$ `EN_ATTENTE_GESTIONNAIRE`).
* Seul un utilisateur avec le rôle **`GESTIONNAIRE`** (ou `ADMIN`) peut exécuter `validerParGestionnaire(demandeId, gestionnaireId)` qui passe le statut à `VALIDEE_GESTIONNAIRE` (ou `ENVOYEE`) et enregistre l'action dans `historiques` avec l'ID du gestionnaire.
* Ajouter le bouton **"Valider (Gestionnaire)"** dans la vue `demandes-achat/detail.html`, visible uniquement si `session.userConnecte.role.libelle == 'GESTIONNAIRE'`.

---

#### 2. Dev 5 : Gestionnaire DemandeStock, Livraison & Critères Admin/Manager

Dev 5 exploite les tables existantes (`demandes_achat`, `mouvements`, `details_mouvements`, `stocks`, `historiques`, `criteres`) sans toucher aux fichiers d'authentification de Dev 4 ni au dispatch fournisseurs de Dev 2.

* **Demande de stock (Gestionnaire $\leftrightarrow$ Base) :**
* Exploiter `DemandeAchat` + `Stock` : permettre au Gestionnaire de consulter les demandes issues des départements ou des alertes stock (`stock.quantite <= stock.stockMinimum`), vérifier la disponibilité en base (`stocks`), et soit :
* **Satisfait depuis le stock interne :** créer automatiquement un `Mouvement` de type `SORTIE` (ou `TRANSFERT` entre départements) via `MouvementService` et décrémenter `Stock.quantite`.
* **Stock insuffisant :** basculer la demande vers le circuit d'achat (`VALIDEE_GESTIONNAIRE`) pour que Dev 2/Dev 3 lancent la consultation fournisseurs.
* **Module Livraison (Réception de commande $\rightarrow$ Mise à jour du Stock) :**
* Lorsqu'une `FournisseurReponse` est `RETENUE` (flux Dev 2/3) ou qu'une demande est validée, ajouter une action **"Enregistrer la livraison"** (`/demandes-achat/{id}/livraison`) :
* Génère un `Mouvement` de type `ENTREE` (référence `LIV-DA-{id}`, statut `VALIDE`, département destinataire).
* Crée les `DetailMouvement` correspondants aux quantités réellement livrées.
* Met à jour automatiquement `Stock.quantite` (`ancienne_quantite + quantite_livree`) et trace l'opération dans `historiques`.
* Passe la `DemandeAchat` au statut `LIVREE` / `CLOTUREE`.
* **Gestion des Critères par l'Admin / Manager :**
* Créer un `CritereController` (`/criteres`) dédié aux rôles **`ADMIN`** et **`MANAGER`** permettant le CRUD complet sur la table `criteres` (créer, renommer, supprimer des critères standards comme *Délai de livraison*, *Garantie*, *Prix unitaire*, *Qualité*) afin qu'ils soient immédiatement disponibles dans les listes déroulantes lors de la création/évaluation des demandes.

---

### Règles de synchronisation Git pour éviter les conflits (Dev 2, 3, 4, 5)

1. **Données SQL (`data.sql`) :** Dev 4 ajoute les rôles (`ADMIN`, `MANAGER`, `GESTIONNAIRE`, `EMPLOYE`) et des comptes de test dans `data.sql` dès le début pour que tout le monde puisse se connecter.
2. **Contrôleurs séparés :**

* Dev 2 travaille sur `FournisseurDemandeController` / `FournisseurDemandeService`.
* Dev 3 travaille sur `DemandeAchatCritereService` et le comparatif des réponses.
* Dev 4 crée `AuthController` + `AuthInterceptor` (sans toucher aux services métier de Dev 2/3/5).
* Dev 5 crée `CritereController` et `LivraisonService` (qui appelle `MouvementRepository`, `StockRepository` et `HistoriqueRepository`).

3. **Intégration finale :** Une fois les branches de Dev 2, 3, 4 et 5 mergées sur `dev`, il suffira d'ajouter les vérifications de rôle (`@RequireRole` ou test de session) sur les endpoints de Dev 2, 3 et 5.
