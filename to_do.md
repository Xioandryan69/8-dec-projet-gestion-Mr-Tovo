# TO-DO.md — Suite et adaptation du projet (Chaîne complète Stock → Facture / Bon de Retour)

**Date d'analyse :** 10 décembre 2026  
**Base analysée :** Code source existant (`src/main/java/entreprise/si/**` et `src/main/resources/templates/**`)  
**Objectif :** Compléter le flux métier bout-en-bout sur la base des tables et entités existantes, sans régression, avec **5 développeurs en parallèle**.

---

## 1. État réel du projet existant (Audit du code)

### Flux cible demandé
```
Stock (Alerte) → Demande d'Achat → Email → Fournisseurs → Critères → Envoi & Proforma → Choix Fournisseur
→ Bon de Commande → Bon de Livraison → Réception / Contrôle :
   ├── [v]   Conforme     → Entrée en Stock + Facture
   └── [pbm] Non-conforme → Bon de Retour (+ ajustement / traçabilité)
```

### Ce qui existe déjà vs. ce qui manque

| Étape du flux | Tables / Entités existantes | État Contrôleur / Service / Vues | Manques identifiés dans le code actuel |
| :--- | :--- | :--- | :--- |
| **1. Stock & Alerte** | `stocks` (`Stock`) | **Opérationnel** (`StockController`, `StockRepository.findStocksEnAlerte`) | Aucun contrôle anti-doublon lors du clic sur « Créer la demande » depuis `stocks/list.html` ; le `<select name="utilisateurId">` du template est ignoré par `DemandeAchatController.creerDepuisAlerte`. |
| **2. Demande d'Achat** | `demandes_achat` (`DemandeAchat`), `details_demande_achat` (`LigneDemande`) | **Opérationnel** (`DemandeAchatController`, `DemandeAchatService`, `SatisfactionStockService`) | Le bouton d'appel à `/satisfaire-stock` manque dans `demandes-achat/detail.html` ; `satisfaireDepuisStock` prend un `utilisateurId` en paramètre au lieu de `HttpSession` ; pas de statuts aval (`COMMANDEE`, `LIVREE`). |
| **3. Critères & Fournisseurs** | `criteres` (`Critere`), `demande_achat_criteres`, `fournisseurs`, `categorie_fournisseurs` | **Opérationnel** (`CritereController`, `FournisseurController`, `FournisseurCritereService`) | Moteur de scoring prêt (40 % prix, 20 % proximité, 25 % délai, 15 % spécialité), mais dépend de la saisie des réponses proforma. |
| **4. Envoi Email & Proforma** | `fournisseur_demandes`, `details_fournisseur_demande`, `fournisseur_reponses`, `details_fournisseur_reponse`, `fournisseur_reponse_criteres` | **Partiel** (`FournisseurDemandeController`, `FournisseurDemandeService`, `EmailService`) | **Bloquant :** `recevoirResponse()` crée la réponse sans aucun formulaire pour saisir les prix/délais (`FournisseurReponseCritere`), donc le comparatif affiche des scores prix/délai à 0. `EmailService` n'inclut pas les critères demandés ni la référence d'envoi. |
| **5. Choix Fournisseur** | `fournisseur_reponses` (`statut = RETENUE / REJETEE`) | **Partiel** (`FournisseurDemandeController.valider`) | La validation d'une réponse `RETENUE` ne génère pas encore de `BonCommande` et aucun bouton de passage en commande n'existe sur `comparaison.html` ou `envoi-fournisseurs.html`. |
| **6. Bon de Commande** | `bons_commande` (`BonCommande`), `details_bon_commande` (`DetailBonCommande`) | **Entités & Repositories uniquement** | **Zéro Service, zéro Controller, zéro Template HTML.** |
| **7. Bon de Livraison & Réception** | `bons_livraison`, `details_bon_livraison`, `bons_reception`, `details_bon_reception` | **Entités & Repositories uniquement** | **Zéro Service, zéro Controller, zéro Template HTML.** (`LivraisonService` actuel court-circuite `BonCommande`/`BonLivraison` et n'a pas de vue). |
| **8. Branche `[v]` Facture** | *Aucune entité Java ni repository* | **Inexistant** | À créer (`Facture`, `DetailFacture` + script SQL compatible `ddl-auto=validate`) relié à `BonCommande` / `BonLivraison` / `BonReception`. |
| **9. Branche `[pbm]` Bon de Retour** | `bons_retour` (`BonRetour`), `details_bon_retour` (`DetailBonRetour`) | **Entités & Repositories uniquement** | **Zéro Service, zéro Controller, zéro Template HTML.** |

---

## 2. Répartition des tâches en parallèle (5 Développeurs)

Chaque développeur possède un périmètre de fichiers isolé pour coder en parallèle sans conflit Git.

| Dev | Module principal | Packages / Fichiers attribués (exclusifs) |
| :--- | :--- | :--- |
| **Dev 1** | Amont : Stock Alerte → Demande → Saisie Proforma → Choix | `StockController`, `DemandeAchat*`, `FournisseurDemande*`, `EmailService`, `FournisseurCritereService`, vues `stocks/`, `demandes-achat/`, `fournisseurs/comparaison.html` |
| **Dev 2** | **Bon de Commande** (`bons_commande`) | `BonCommandeService`, `BonCommandeController`, `BonCommandeRepository`, `DetailBonCommandeRepository`, vues `templates/bons-commande/*` |
| **Dev 3** | **Bon de Livraison & Bon de Réception** (`bons_livraison`, `bons_reception`) | `BonLivraisonService`, `BonLivraisonController`, `BonReceptionService`, `BonReceptionController`, repositories associés, vues `templates/bons-livraison/*` et `templates/bons-reception/*` |
| **Dev 4** | **Branche `[pbm]` Bon de Retour** (`bons_retour`) | `BonRetourService`, `BonRetourController`, `BonRetourRepository`, `DetailBonRetourRepository`, vues `templates/bons-retour/*` |
| **Dev 5** | **Branche `[v]` Facturation + Dashboards + Tests** | `Facture` & `DetailFacture` (model/repo/service/controller), script SQL `db/upgrade_factures.sql`, vues `templates/factures/*`, `DashboardAdmin`, `DashboardManager`, tests JUnit |

---

## 3. Détail des tâches par développeur

### Dev 1 — Finalisation Amont : Alerte Stock, Proforma & Passerelle Commande
1. **Alerte Stock & Satisfaction interne (`stocks/`, `demandes-achat/`) :**
   - Dans `DemandeAchatService.creerDepuisAlerteStock`, vérifier s'il existe déjà une `DemandeAchat` `BROUILLON` pour le même `(departement, produit)` afin d'éviter les doublons.
   - Nettoyer `stocks/list.html` (retirer le `<select name="utilisateurId">` inutile) et corriger `DemandeAchatController.satisfaireDepuisStock` pour lire l'utilisateur connecté depuis `HttpSession`.
   - Ajouter le bouton **"Satisfaire depuis le stock"** dans `demandes-achat/detail.html` (visible si `statut == 'VALIDEE'`).
2. **Saisie des offres / proformas (`FournisseurReponseCritere`) :**
   - Ajouter dans `FournisseurDemandeController` et `FournisseurDemandeService` un écran/formulaire de saisie des prix unitaires, délais et critères proposés par le fournisseur lors de la réception d'une proforma (`FournisseurReponse` + `DetailFournisseurReponse` + `FournisseurReponseCritere`).
   - Permettre ainsi à `FournisseurCritereService.evaluerFournisseurs` de calculer des scores réels.
3. **Email & Passerelle vers Bon de Commande :**
   - Enrichir `EmailService.envoyerDemandeAchatFournisseur` avec la référence `FournisseurDemande.reference` et les critères demandés par ligne (`DemandeAchatCritere`). Corriger la gestion d'erreur d'envoi pour afficher un message clair à l'utilisateur.
   - Ajouter sur `demandes-achat/envoi-fournisseurs.html` et `fournisseurs/comparaison.html` le bouton **"Créer le Bon de Commande"** pointant vers `/bons-commande/nouveau?reponseId={id}` dès qu'une réponse est `RETENUE`.

---

### Dev 2 — Module Bon de Commande (`BonCommande` & `DetailBonCommande`)
1. **Repositories (`JOIN FETCH`) :**
   - Compléter `BonCommandeRepository` et `DetailBonCommandeRepository` avec des requêtes `JOIN FETCH` (`demandeAchat`, `fournisseur`, `departement`, `utilisateur`, `details` + `produit`) car `spring.jpa.open-in-view=false`.
2. **Service `BonCommandeService` :**
   - `creerDepuisReponse(Integer reponseId, Utilisateur utilisateur)` : pré-remplit le `BonCommande` depuis la `FournisseurReponse` (`RETENUE`), récupère les `prix_unitaire` depuis `FournisseurReponseCritere` (critère prix) et les `quantite_commandee` depuis `LigneDemande`, calcule `montantTotal`.
   - `creerManuel(...)` : création/modification tant que `statut == 'BROUILLON'`.
   - Transitions de statut : `BROUILLON` → `VALIDE` → `ENVOYE` → `PARTIELLEMENT_LIVRE` → `LIVRE` (ou `ANNULE`).
   - Tracer les validations/annulations dans `historiques`.
3. **Contrôleur `BonCommandeController` (`/bons-commande`) & Vues :**
   - `GET /bons-commande` (`list.html` avec filtres statut/fournisseur), `GET /bons-commande/nouveau` (`form.html`), `GET /bons-commande/{id}` (`detail.html` avec vue imprimable), `POST /{id}/valider`, `POST /{id}/envoyer-email`, `POST /{id}/annuler`.
   - Ajouter un bouton **"Enregistrer une livraison"** sur `detail.html` vers `/bons-livraison/nouveau?bonCommandeId={id}`.

---

### Dev 3 — Module Bon de Livraison & Contrôle Réception (`[v]` vs `[pbm]`)
1. **Module Bon de Livraison (`BonLivraisonService`, `BonLivraisonController`, `/bons-livraison`) :**
   - Générer une référence unique (`BL-YYYY-XXXX`) et lier au `BonCommande`.
   - Vérifier lors de la saisie des `DetailBonLivraison` que `cumul(quantite_livree) <= quantite_commandee` pour chaque `DetailBonCommande`.
   - Mettre à jour le statut du `BonCommande` (`PARTIELLEMENT_LIVRE` ou `LIVRE`) à la validation du BL.
   - Vues : `bons-livraison/list.html`, `form.html`, `detail.html` (avec bouton **"Effectuer le contrôle réception"** → `/bons-reception/nouveau?bonLivraisonId={id}`).
2. **Module Bon de Réception & Aiguillage (`BonReceptionService`, `BonReceptionController`, `/bons-reception`) :**
   - Saisir les quantités réellement conformes (`DetailBonReception.quantiteRecu`) et les anomalies (`motifDetail`, `motifGeneral`) par rapport au `BonLivraison`.
   - **Branche `[v]` (Tout conforme : `quantiteRecu == quantiteLivree` et aucun défaut) :**
     - Passer `BonReception.statut = "CONFORME"`.
     - Générer automatiquement un `Mouvement` (`ENTREE`, statut `VALIDE`), incrémenter `Stock.quantite` (+ création `Stock` si absent) et tracer dans `Historique`.
     - Afficher le bouton **"Générer la Facture"** (`/factures/nouvelle?bonLivraisonId={id}`).
   - **Branche `[pbm]` (Non-conforme / écart : `quantiteRecu < quantiteLivree` ou défaut constaté) :**
     - Passer `BonReception.statut = "NON_CONFORME"` (ou `"PARTIELLEMENT_CONFORME"`).
     - N'entrer en `Stock` que la `quantiteRecu` conforme (si `> 0`).
     - Afficher / déclencher directement **"Créer un Bon de Retour"** (`/bons-retour/nouveau?bonLivraisonId={id}&bonReceptionId={id}`).

---

### Dev 4 — Branche `[pbm]` : Module Bon de Retour (`BonRetour` & `DetailBonRetour`)
1. **Repositories (`JOIN FETCH`) :**
   - Compléter `BonRetourRepository` et `DetailBonRetourRepository` avec chargement des relations (`bonLivraison`, `bonCommande`, `fournisseur`, `utilisateur`, `details` + `produit`).
2. **Service `BonRetourService` :**
   - `creerDepuisLivraisonOuReception(Long bonLivraisonId, Long bonReceptionId, ...)` : pré-remplit les quantités en anomalie (`quantite_livree - quantite_recu`).
   - Contrôle métier : `quantite_retournee > 0` et `cumul(quantite_retournee) <= quantite_livree`.
   - Gestion du stock :
     - Si le retour intervient **après** une entrée en stock (ex. défaut découvert après réception), générer un `Mouvement` de type `SORTIE` (motif `RETOUR_FOURNISSEUR`), décrémenter `Stock.quantite` et tracer dans `Historique`.
     - Si le retour intervient **au moment du contrôle réception** (marchandise refusée à l'arrivée, non entrée en stock), ne pas décrémenter `Stock` mais enregistrer l'événement dans `Historique`.
   - Statuts : `BROUILLON` → `VALIDE` → `ENVOYE` → `CLOTURE` (ou `ANNULE`).
3. **Contrôleur `BonRetourController` (`/bons-retour`) & Vues :**
   - `GET /bons-retour` (`list.html`), `GET /bons-retour/nouveau` (`form.html`), `GET /bons-retour/{id}` (`detail.html`), `POST /{id}/valider`, `POST /{id}/envoyer-email`.
   - Ajouter une méthode dédiée dans `EmailService` (ou un `NotificationRetourService` appelant `JavaMailSender` pour ne pas éditer le même fichier que Dev 1) afin de notifier le fournisseur du retour avec motifs et quantités.

---

### Dev 5 — Branche `[v]` : Facturation (`Facture`) & Intégration Globale
1. **Schéma SQL & Entités (`ddl-auto=validate`) :**
   - Créer le script `src/main/resources/db/upgrade_factures.sql` (exécuté au démarrage via `spring.sql.init`) avec `CREATE TABLE IF NOT EXISTS factures` et `details_facture` :
     - `factures` : `id`, `reference` (unique), `id_bon_commande`, `id_bon_livraison`, `id_fournisseur`, `utilisateur_id`, `date_facture`, `date_echeance`, `montant_ht`, `tva`, `montant_ttc`, `statut` (`BROUILLON`, `VALIDEE`, `PAYEE`, `LITIGE`), `observation`.
     - `details_facture` : `id`, `id_facture`, `id_produit`, `quantite_facturee`, `prix_unitaire`, `montant_ligne`.
   - Créer les entités JPA `Facture`, `DetailFacture` et leurs repositories.
2. **Service `FactureService` & Contrôleur `FactureController` (`/factures`) :**
   - Rapprochement **3 voies** (`BonCommande` vs `BonLivraison`/`BonReception` vs `Facture`) :
     - Interdire la validation d'une facture si aucun `BonReception` `CONFORME` (ou `PARTIELLEMENT_CONFORME`) n'existe pour les quantités facturées.
     - Calcul automatique `montant_ht`, `tva`, `montant_ttc` et détection d'écart de prix/quantité (`LITIGE` si écart).
   - Workflow : `BROUILLON` → `VALIDEE` → `PAYEE` (avec traçabilité `Historique`).
   - Vues : `templates/factures/list.html`, `form.html`, `detail.html` (imprimable).
3. **Intégration Dashboards & Tests :**
   - Mettre à jour `DashboardAdmin`, `DashboardManager`, `admin/dashboard.html` et `manager/dashboard.html` avec les compteurs et liens vers `/bons-commande`, `/bons-livraison`, `/bons-reception`, `/bons-retour` et `/factures`.
   - Écrire les tests unitaires JUnit (`BonCommandeServiceTest`, `BonReceptionServiceTest`, `BonRetourServiceTest`, `FactureServiceTest`).

---

## 4. Contrats d'interface & Règles Git (Zéro conflit)

1. **Contrats partagés entre branches :**
   - **Dev 1 → Dev 2 :** `FournisseurReponse` (`statut = "RETENUE"`) + `FournisseurReponseCritere` (prix unitaire & délai).
   - **Dev 2 → Dev 3 :** `BonCommande` (`statut = "VALIDE" / "ENVOYE"`) + `DetailBonCommande`.
   - **Dev 3 → Dev 4 :** `BonLivraison` + `BonReception` (`statut = "NON_CONFORME"` / `"PARTIELLEMENT_CONFORME"`).
   - **Dev 3 → Dev 5 :** `BonLivraison` + `BonReception` (`statut = "CONFORME"`).
2. **Règle d'isolation :**
   - Chaque dev travaille sur une branche dédiée (`feat/dev1-proforma`, `feat/dev2-bon-commande`, `feat/dev3-livraison-reception`, `feat/dev4-bon-retour`, `feat/dev5-facture-integration`).
   - Ne pas modifier `AuthInterceptor` ni `WebConfig` (les nouvelles routes `/bons-commande/**`, `/bons-livraison/**`, `/bons-reception/**`, `/bons-retour/**`, `/factures/**` sont déjà protégées automatiquement par `addPathPatterns("/**")`).
   - Dev 5 merge en dernier les liens de navigation dans les dashboards après validation des URLs de Dev 2, 3 et 4.
