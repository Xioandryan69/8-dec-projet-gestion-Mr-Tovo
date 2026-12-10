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

### Commits de référence

- `082c2ae`, `4338cf3` — finalisation de la demande d'achat et du flux fournisseur.
- `5e78713`, `30f5a45` — courriels, réponses fournisseurs et corrections.
- `b39df2d`, `a7affaf` — comparaison Groq et règles de validation.
- `22d28aa` — module Bon de Commande.
- `8c89e79` — affichage de la suggestion Groq dans le formulaire Bon de Commande.

## À faire / à vérifier

- [ ] Effectuer un parcours complet avec la base locale : création de demande, critères, envoi, proforma, analyse Groq et création de commande.
- [ ] Vérifier en exécution réelle les migrations SQL et le rendu des vues Thymeleaf.
- [ ] Configurer `GROQ_API_KEY` dans l'environnement local/de déploiement, sans committer la clé.
- [ ] Implémenter les contrôleurs et vues Bon de Livraison / Bon de Réception. Le lien `/bons-livraison/nouveau` est présent, mais la route correspondante n'est pas encore implémentée.
- [ ] Implémenter le workflow Bon de Retour.
- [ ] Implémenter la Facturation et son rapprochement avec commande/livraison/réception.
- [ ] Ajouter l'intégration des modules Livraison, Retour et Facture aux tableaux de bord et valider le flux complet de bout en bout.

## Limites du statut

Les tests automatisés actuels passent, mais ils ne remplacent pas un test manuel avec une base de données, des réponses proforma réelles et une clé Groq configurée. Les éléments marqués « à vérifier » nécessitent cette validation d'exécution.
