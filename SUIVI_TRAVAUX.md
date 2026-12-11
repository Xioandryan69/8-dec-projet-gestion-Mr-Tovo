# Suivi des travaux

État vérifié le 11 décembre 2026 à partir du code de la branche et de son historique Git. Les cases cochées correspondent aux fonctionnalités présentes; les cases ouvertes indiquent les prochaines vérifications ou les modules encore à réaliser.

## Terminés

### Dev 1 — Demande d'achat, fournisseurs et proformas

- [x] Créer des demandes avec produits, quantités et critères/valeurs par ligne.
- [x] Créer ou réutiliser les libellés de critères sans créer de doublons.
- [x] Éviter les demandes brouillon dupliquées depuis les alertes stock et prendre l'utilisateur depuis la session.
- [x] Saisir/importer les réponses proforma, avec prix, délai et critères proposés.
- [x] Inclure les références et les critères demandés dans les courriels; permettre le renvoi après échec.
- [x] Exposer le classement comparatif des offres.

### Analyse Groq

- [x] Comparer les offres selon les critères sélectionnés, avec références fournisseur anonymisées.
- [x] Enregistrer les analyses et valider les rangs, scores et critères retournés.
- [x] Garder la décision de retenir une offre à la charge d'une personne.
- [x] Afficher dans le formulaire manuel du bon de commande l'évaluation du fournisseur choisi, si une analyse existe pour la demande.

### Dev 2 — Bons de commande

- [x] Ajouter les chargements de données nécessaires malgré `spring.jpa.open-in-view=false`.
- [x] Créer un bon depuis une réponse retenue ou manuellement; limiter l'édition aux brouillons.
- [x] Ajouter liste, formulaire, détail imprimable, filtres, transitions de statut, courriel et historique.
- [x] Ajouter les tests unitaires du service et les liens vers la création de commande.
- [x] Exécuter `mvn test -q` et `git diff --check` avec succès.

### Dev 3 — Livraison et contrôle de réception

- [x] Créer les bons de livraison avec référence `BL-YYYY-XXXX`, détails, brouillons et pages de liste/formulaire/détail.
- [x] Verrouiller le bon de commande et contrôler le cumul livré/réservé par ligne; mettre le bon de commande à jour après validation.
- [x] Créer les contrôles de réception avec quantités conformes et motifs d'écart; limiter à une réception active par bon de livraison.
- [x] Classer la réception `CONFORME`, `PARTIELLEMENT_CONFORME` ou `NON_CONFORME`.
- [x] Pour les quantités conformes positives, créer et valider un mouvement `ENTREE`; `MouvementService` met à jour le stock et l'historique.
- [x] Ajouter les liens vers le contrôle de réception, la facture et le bon de retour.
- [x] Tester les références, dépassements cumulés, mise à jour des statuts de commande et les trois issues de réception.

### Module — Bons de retour fournisseur

- [x] Charger les relations du bon de livraison, commande, fournisseur, utilisateur, détails et produits dans les dépôts.
- [x] Préremplir les retours au contrôle avec les quantités refusées; contrôler les cumuls par rapport aux quantités livrées.
- [x] Après mise en stock, générer une sortie `RETOUR_FOURNISSEUR` qui décrémente le stock et trace l'historique.
- [x] Au contrôle réception, tracer l'événement dans l'historique sans mouvement ni décrément du stock.
- [x] Ajouter la notification courriel et les transitions `BROUILLON` → `VALIDE` → `ENVOYE` → `CLOTURE`, avec annulation des brouillons.
- [x] Ajouter les vues liste/formulaire/détail, les contrôleurs et les tests des deux branches de retour.

### Commits de référence

- `082c2ae`, `4338cf3` — finalisation de la demande d'achat et du flux fournisseur.
- `5e78713`, `30f5a45` — courriels, réponses fournisseurs et corrections.
- `b39df2d`, `a7affaf` — comparaison Groq et règles de validation.
- `22d28aa` — module Bon de Commande.
- `8c89e79` — affichage de la suggestion Groq dans le formulaire Bon de Commande.

## À faire / à vérifier

- [ ] Effectuer un parcours complet avec la base locale : création de demande, critères, envoi, proforma, analyse Groq, commande, livraison et réception.
- [ ] Vérifier en exécution réelle les migrations SQL et le rendu des vues Thymeleaf.
- [ ] Configurer `GROQ_API_KEY` dans l'environnement local/de déploiement, sans committer la clé.
- [ ] Implémenter la Facturation et son rapprochement avec commande/livraison/réception. La vue conforme fournit le lien, mais `/factures/nouvelle` reste à créer.
- [ ] Ajouter l'intégration des modules Livraison, Retour et Facture aux tableaux de bord et valider le flux complet de bout en bout.

## Limites du statut

Les tests automatisés actuels passent, mais ils ne remplacent pas un test manuel avec une base de données, des réponses proforma réelles et une clé Groq configurée. Le module Facturation reste à intégrer.
