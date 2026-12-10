# Cahier des Charges : Application de Gestion de Stock, Inventaires & Achats

## 1. Présentation Générale & Objectifs

Ce document définit les spécifications fonctionnelles de l'application de gestion de stock, de mouvements logistiques, d'inventaires et d'approvisionnement (demandes d'achat et consultation fournisseurs).

### 1.1. Rôles et Habilitations (Profils Utilisateurs)

L'application s'appuie sur trois rôles principaux et des statuts de compte (`ACTIF` / `INACTIF`) :

* **ADMINISTRATEUR** : Accès complet à la configuration système, aux référentiels (géographie, départements, catégories, produits, critères), à la gestion des utilisateurs/employés et à l'ensemble des modules opérationnels.
* **GESTIONNAIRE** : Validation des demandes d'achat, supervision des stocks, validation des mouvements et des inventaires, évaluation des fournisseurs.
* **UTILISATEUR (Acheteur / Agent opérationnel)** : Création des demandes d'achat, saisie des mouvements de stock, réalisation des inventaires physiques, envoi des demandes de devis et saisie des réponses fournisseurs.

---

## 2. Architecture des Pages & Spécifications Fonctionnelles

### Page 1 : Authentification & Sécurité (`/login`)

* **Objectif** : Contrôler l'accès à l'application selon le rôle et le statut du compte.
* **Fonctionnalités attendues** : Formulaire de connexion (`login`, `mot_de_passe`), vérification de l'état du compte (`ACTIF` requis).
* **Actions & Résultats attendus** :

| Action Utilisateur | Traitement Système | Résultat Attendu |
| :--- | :--- | :--- |
| Saisir `login` et `mot_de_passe` valides avec statut `ACTIF` | Vérification des identifiants et du `statut_id` dans `utilisateurs` | Connexion réussie, création de la session et redirection vers le Tableau de bord selon le rôle. |
| Tenter une connexion avec un compte `INACTIF` (ex. compte gestionnaire désactivé) | Contrôle du statut utilisateur (`statut_id = 2`) | Accès refusé avec affichage d'un message d'erreur explicite (*"Compte inactif, veuillez contacter l'administrateur"*). |
| Saisir des identifiants erronés | Vérification échouée | Affichage d'une alerte d'authentification invalide sans révéler quel champ est incorrect. |

---

### Page 2 : Tableau de Bord (`/dashboard`)

* **Objectif** : Offrir une vue synthétique de l'état des stocks, des alertes et des tâches en attente.
* **Fonctionnalités attendues** :
  * Indicateurs clés (KPI) : Nombre total de produits, valeur/volume des stocks, demandes d'achat en cours, inventaires ouverts.
  * Alertes de stock critique (`quantite < stock_minimum` par département).
  * Accès rapide aux actions en attente (ex. demandes à valider pour le Gestionnaire).
* **Actions & Résultats attendus** :

| Action Utilisateur | Traitement Système | Résultat Attendu |
| :--- | :--- | :--- |
| Consulter le tableau de bord | Agrégation des tables `stocks`, `demandes_achat`, `mouvements` | Affichage des compteurs à jour et mise en évidence en rouge des articles sous le seuil minimum (ex. *Ordinateur portable HP* au département *INFO* : stock `2` < minimum `5`). |
| Cliquer sur une alerte de rupture | Filtrage et redirection | Redirection vers la création d'une demande d'achat ou la fiche produit concernée. |

---

### Page 3 : Administration — Utilisateurs & Employés (`/admin/utilisateurs`, `/admin/employes`)

* **Objectif** : Gérer les comptes d'accès et les fiches du personnel rattachées.
* **Fonctionnalités attendues** :
  * CRUD complet sur les employés (`matricule`, `nom`, `prenom`, `date_naissance`, `email`, `telephone`, `date_embauche`, `statut_id` : `ACTIF`, `INACTIF`, `SUSPENDU`).
  * CRUD sur les comptes utilisateurs (`login`, `mot_de_passe`, `role_id`, `statut_id`) et liaison à un employé.
  * Activation / Désactivation rapide d'un compte.
* **Actions & Résultats attendus** :

| Action Utilisateur | Traitement Système | Résultat Attendu |
| :--- | :--- | :--- |
| Créer ou modifier un employé | Validation de l'unicité du `matricule` et insertion/mise à jour dans `employes` | La fiche employé est enregistrée et visible dans la liste avec son statut. |
| Créer un compte utilisateur et l'associer à un employé | Vérification de l'unicité du `login`, attribution du `role_id` et du `statut_id` | Le compte est créé dans `utilisateurs` et lié via `utilisateur_id`. |
| Désactiver un utilisateur / gestionnaire | Passage du `statut_id` à `INACTIF` (`id = 2`) | L'utilisateur ne peut plus se connecter ; son historique d'actions reste conservé en base. |

---

### Page 4 : Référentiels Géographiques & Organisationnels (`/referentiels/organisation`)

* **Objectif** : Structurer l'implantation géographique et les services de l'entreprise.
* **Fonctionnalités attendues** : Gestion des Provinces (`provinces`), Villes (`villes`), et Départements (`departements` avec `code`, `libelle`, `ville_id`).
* **Actions & Résultats attendus** :

| Action Utilisateur | Traitement Système | Résultat Attendu |
| :--- | :--- | :--- |
| Ajouter une province / ville | Insertion avec contrôle d'unicité `(libelle, province_id)` | La localité devient disponible pour le rattachement des départements et des fournisseurs. |
| Créer un département (ex. `INFO`, `RH`, `COMPTA`, `LOG`) | Enregistrement du code unique et liaison à une ville | Le département est disponible pour la gestion des stocks, mouvements, inventaires et demandes d'achat. |

---

### Page 5 : Catalogue — Catégories & Produits (`/catalogue`)

* **Objectif** : Administrer la nomenclature des articles gérés en stock.
* **Fonctionnalités attendues** :
  * Gestion des catégories (`libelle`, `description`, `statut` actif/inactif).
  * Gestion des produits (`libelle`, `description`, `id_categorie`, `statut` actif/inactif).
* **Actions & Résultats attendus** :

| Action Utilisateur | Traitement Système | Résultat Attendu |
| :--- | :--- | :--- |
| Créer / Modifier une catégorie | Enregistrement dans `categories` | La catégorie apparaît dans les filtres et formulaires produits (si `statut = TRUE`). |
| Désactiver une catégorie ou un produit (`statut = FALSE`) | Mise à jour du booléen `statut` | L'élément est masqué des nouvelles opérations (mouvements, demandes d'achat) tout en préservant l'historique. |
| Créer un produit | Liaison à une catégorie active et enregistrement dans `produits` | Le produit est prêt à être mouvementé ou commandé. |

---

### Page 6 : Consultation des Stocks (`/stocks`)

* **Objectif** : Suivre en temps réel les quantités disponibles par produit et par département.
* **Fonctionnalités attendues** :
  * Tableau croisé `Produit × Département` affichant `quantite` et `stock_minimum`.
  * Filtres par département, catégorie, ou état d'alerte (en rupture / sous le seuil).
  * Paramétrage du seuil `stock_minimum` par couple `(id_produit, id_departement)`.
* **Actions & Résultats attendus** :

| Action Utilisateur | Traitement Système | Résultat Attendu |
| :--- | :--- | :--- |
| Filtrer par département (ex. `Informatique`) | Requête sur `stocks` filtrée par `id_departement` | Affichage des quantités exactes présentes dans ce département. |
| Modifier le `stock_minimum` d'un article | Mise à jour de `stocks.stock_minimum` | Recalcul immédiat des indicateurs d'alerte si `quantite < stock_minimum`. |

---

### Page 7 : Gestion des Mouvements de Stock (`/mouvements`)

* **Objectif** : Tracer toutes les entrées, sorties et transferts de matériel entre départements.
* **Fonctionnalités attendues** :
  * Création d'un mouvement (`reference`, `type` : `ENTREE` | `SORTIE` | `TRANSFERT`, `motif`, `id_departement`, statut initial `BROUILLON`).
  * Ajout/modification des lignes de détail (`details_mouvements` : `id_produit`, `quantite`).
  * Workflow de validation (`BROUILLON` $\rightarrow$ `VALIDE` ou `ANNULE`).
  * Journalisation automatique dans l'historique (`historiques`).
* **Actions & Résultats attendus** :

| Action Utilisateur | Traitement Système | Résultat Attendu |
| :--- | :--- | :--- |
| Enregistrer un mouvement en `BROUILLON` | Insertion dans `mouvements` et `details_mouvements` | Le mouvement est sauvegardé sans impacter les quantités en stock. |
| Valider un mouvement (`VALIDE`) | 1\. Vérification du stock disponible (pour `SORTIE`/`TRANSFERT`)<br>2. Mise à jour de `stocks.quantite`<br>3. Insertion dans `historiques` (`ancienne_quantite`, `nouvelle_quantite`) | Le statut passe à `VALIDE`, le stock du département est incrémenté/décrémenté et une trace immuable est créée dans `historiques`. |
| Annuler un mouvement (`ANNULE`) | Changement de statut à `ANNULE` | Le mouvement est clôturé sans modification des stocks. |

---

### Page 8 : Historique & Traçabilité des Stocks (`/historiques`)

* **Objectif** : Fournir un journal d'audit complet de toutes les variations de stock.
* **Fonctionnalités attendues** : Consultation en lecture seule des mouvements validés (`id_mouvement`, `produit`, `département`, `utilisateur`, `type_mouvement`, `quantite`, `ancienne_quantite`, `nouvelle_quantite`, `motif`, date).
* **Actions & Résultats attendus** :

| Action Utilisateur | Traitement Système | Résultat Attendu |
| :--- | :--- | :--- |
| Rechercher par produit, département ou type de mouvement | Interrogation de la table `historiques` | Affichage chronologique permettant de reconstituer l'évolution exacte du stock d'un article. |

---

### Page 9 : Gestion des Inventaires Physiques (`/inventaires`)

* **Objectif** : Contrôler la concordance entre le stock théorique informatique et le comptage physique réel.
* **Fonctionnalités attendues** :
  * Création d'une session d'inventaire (`reference`, `id_departement`, `utilisateur_id`, `observation`, statut `EN_COURS`).
  * Chargement automatique des produits du département avec leur `quantite_theorique`.
  * Saisie des quantités comptées (`quantite_physique`) dans `details_inventaire`.
  * Validation de l'inventaire (`VALIDE`) et régularisation des écarts.
* **Actions & Résultats attendus** :

| Action Utilisateur | Traitement Système | Résultat Attendu |
| :--- | :--- | :--- |
| Démarrer un inventaire pour un département | Création de l'en-tête (`EN_COURS`) et copie des quantités actuelles de `stocks` vers `quantite_theorique` | La feuille de comptage est générée avec les stocks théoriques figés au lancement. |
| Saisir les `quantite_physique` | Mise à jour de `details_inventaire` et calcul automatique de l'écart ($\text{Écart} = Q_{\text{physique}} - Q_{\text{théorique}}$) | Les écarts positifs ou négatifs (ex. Théorique `5` vs Physique `4` $\rightarrow$ `-1`) sont affichés en temps réel. |
| Valider l'inventaire (`VALIDE`) | Passage du statut à `VALIDE` et alignement/régularisation du stock réel | L'inventaire est verrouillé en modification et les stocks sont mis à jour selon le comptage validé. |

---

### Page 10 : Référentiel Fournisseurs & Critères d'Évaluation (`/fournisseurs`, `/criteres`)

* **Objectif** : Gérer la base fournisseurs, leurs domaines d'activité et les critères de sélection.
* **Fonctionnalités attendues** :
  * CRUD Fournisseurs (`nom`, `email`, `telephone`, `adresse`, `ville_id`, `statut_risque` : `NORMAL`, `A_RISQUE`, `BLOQUE`).
  * Association aux catégories de produits fournies (`categorie_fournisseurs`).
  * Gestion des critères d'évaluation (`criteres` : *Prix*, *Délai de livraison*, *Fiabilité*, *Qualité*, *Garantie*).
* **Actions & Résultats attendus** :

| Action Utilisateur | Traitement Système | Résultat Attendu |
| :--- | :--- | :--- |
| Créer ou modifier un fournisseur et ses catégories | Insertion dans `fournisseurs` et liaison dans `categorie_fournisseurs` | Le fournisseur est éligible aux appels d'offres pour les produits appartenant à ses catégories. |
| Classer un fournisseur en `BLOQUE` ou `A_RISQUE` | Mise à jour de `statut_risque` | Un fournisseur `BLOQUE` est exclu des nouvelles consultations (ou signalé par une alerte bloquante). |

---

### Page 11 : Demandes d'Achat (`/demandes-achat`)

* **Objectif** : Formaliser les besoins d'approvisionnement des départements et gérer leur validation hiérarchique.
* **Fonctionnalités attendues** :
  * Création d'une demande (`motif`, `id_departement`, `utilisateur_id`, statut initial `BROUILLON`).
  * Ajout des lignes de produits demandés (`details_demande_achat` : `id_produit`, `quantite`).
  * Définition des critères cibles par ligne (`demande_achat_criteres` : ex. *Prix* = `'Budget test'`, *Délai* = `'10 jours'`).
  * Workflow de validation : `BROUILLON` $\rightarrow$ `EN_ATTENTE_GESTIONNAIRE` $\rightarrow$ `VALIDEE_GESTIONNAIRE` (ou `REJETEE`) $\rightarrow$ `EN_EVALUATION` $\rightarrow$ `CLOTUREE`.
* **Actions & Résultats attendus** :

| Action Utilisateur | Traitement Système | Résultat Attendu |
| :--- | :--- | :--- |
| Créer et soumettre une demande au gestionnaire | Contrôle de présence d'au moins un produit et passage au statut `EN_ATTENTE_GESTIONNAIRE` | La demande devient visible dans la file de validation du Gestionnaire et n'est plus modifiable par le demandeur. |
| Valider la demande (Rôle `GESTIONNAIRE`) | Vérification du rôle et passage au statut `VALIDEE_GESTIONNAIRE` | La demande est approuvée et peut passer en phase de consultation fournisseurs (`EN_EVALUATION`). |
| Rejeter la demande (Rôle `GESTIONNAIRE`) | Passage au statut `REJETEE` avec motif | Le demandeur est notifié du rejet de sa demande. |

---

### Page 12 : Consultation Fournisseurs & Comparateur d'Offres (`/demandes-achat/:id/evaluation`)

* **Objectif** : Solliciter les fournisseurs, enregistrer leurs devis et comparer objectivement les propositions.
* **Fonctionnalités attendues** :
  * Sélection des fournisseurs à consulter (`fournisseur_demandes` avec génération d'une `reference` unique, statut `ENVOYEE`).
  * Suivi par ligne de produit (`details_fournisseur_demande` : `ENVOYEE` / `REPONDU`).
  * Saisie des réponses fournisseurs (`fournisseur_reponses` statut `RECUE`, `details_fournisseur_reponse` statut `PROPOSE`, et valeurs par critère dans `fournisseur_reponse_criteres`).
  * Tableau comparatif multi-critères (Prix, Délai, Statut de risque, Complétude de l'offre).
* **Actions & Résultats attendus** :

| Action Utilisateur | Traitement Système | Résultat Attendu |
| :--- | :--- | :--- |
| Envoyer la demande de prix à une sélection de fournisseurs | Création des enregistrements `fournisseur_demandes` (`ENVOYEE`) et `details_fournisseur_demande` | Chaque fournisseur consulté dispose d'une référence de suivi dédiée. |
| Saisir l'offre reçue d'un fournisseur (totale ou partielle) | Enregistrement dans `fournisseur_reponses` (`RECUE`), `details_fournisseur_reponse` (`PROPOSE`) et `fournisseur_reponse_criteres`, et mise à jour de `fournisseur_demandes.statut = 'REPONDU'` | L'offre est intégrée au comparateur. Si un produit n'est pas chiffré (ex. *Offre partielle*), il apparaît comme non proposé. |
| Afficher le comparateur d'offres | Agrégation des propositions par produit et comparaison avec les critères de la demande + affichage du `statut_risque` fournisseur | Affichage d'une matrice comparative mettant en évidence :<br>• Le meilleur prix / délai (ex. *Fournisseur local* à `1 200 000` en `5 jours` vs *Fournisseur à risque* à `1 450 000` en `8 jours`)<br>• Les alertes visuelles sur les fournisseurs `A_RISQUE`, `BLOQUE` ou `SANS_REPONSE`. |
| Sélectionner l'offre gagnante et clôturer | Attribution du fournisseur retenu et passage de la demande au statut `CLOTUREE` | La décision d'achat est enregistrée et prête pour la réception en stock (mouvement `ENTREE`). |

---

## 3. Matrice Synthétique des Flux & États

| Entité / Module | États (Statuts) | Transitions Clés |
| :--- | :--- | :--- |
| **Utilisateur** | `ACTIF`, `INACTIF` | Activation / Désactivation par l'Administrateur (`statuts_utilisateurs`). |
| **Employé** | `ACTIF`, `INACTIF`, `SUSPENDU` | Gestion RH par l'Administrateur (`statuts_employes`). |
| **Mouvement de stock** | `BROUILLON`, `VALIDE`, `ANNULE` | La validation met à jour `stocks` et alimente `historiques`. |
| **Inventaire** | `EN_COURS`, `VALIDE` | La validation fige les écarts entre `quantite_theorique` et `quantite_physique`. |
| **Fournisseur (Risque)** | `NORMAL`, `A_RISQUE`, `BLOQUE` | Influence l'éligibilité et les alertes lors de l'évaluation des offres. |
| **Demande d'achat** | `BROUILLON`, `EN_ATTENTE_GESTIONNAIRE`, `VALIDEE_GESTIONNAIRE`, `REJETEE`, `EN_EVALUATION`, `CLOTUREE` | Validation obligatoire par un utilisateur ayant le rôle `GESTIONNAIRE`. |
| **Demande Fournisseur** | `ENVOYEE`, `REPONDU` | Passe à `REPONDU` dès l'enregistrement d'une `fournisseur_reponses` (`RECUE`). |