# Guide : créer une demande et préparer l’analyse Groq

## Principe

Groq ne crée pas les critères et ne choisit pas automatiquement le fournisseur. Il compare les offres reçues selon les critères que vous avez définis sur les lignes de la demande. Le classement est une aide à la décision; la retenue d'une offre reste une décision humaine.

## 1. Configurer l'accès à Groq

Définissez `GROQ_API_KEY` dans l'environnement de l'application avant son démarrage. `GROQ_API_URL` et `GROQ_MODEL` sont facultatifs; l'application utilise une URL Groq compatible OpenAI et un modèle par défaut si ces variables ne sont pas définies. Le fichier `ia/.env` est également lu localement et est ignoré par Git.

Ne placez jamais la clé dans un commit ou dans ce document.

## 2. Créer une demande avec des critères comparables

1. Ouvrez `/demandes-achat/new`.
2. Sélectionnez le département et renseignez le motif.
3. Ajoutez au moins un produit et une quantité entière supérieure à zéro.
4. Pour chaque produit, ajoutez les critères qui serviront à comparer les offres :
   - choisissez un critère existant; ou
   - choisissez **Créer un nouveau critère**, saisissez son libellé, puis sa valeur demandée.
5. Pour comparer le même critère sur plusieurs produits, ajoutez-le à chacune des lignes concernées. Utilisez le même libellé et indiquez une valeur demandée pour chaque produit.
6. Utilisez des valeurs précises et comparables, avec leurs unités si nécessaire, par exemple `10 jours`, `12 mois` ou `8 500 MGA/unité`. Évitez les formulations ambiguës.
7. Enregistrez la demande.

Un critère créé dans le catalogue, mais qui n'est associé à aucune ligne de cette demande, ne sera pas proposé dans l'écran de comparaison. Il faut enregistrer à la fois le critère et sa valeur sur une ligne.

Dans le flux Bon de Commande → Livraison → Réception, les quantités sont des unités entières : le stock et les détails de mouvement sont stockés en entiers.

## 3. Obtenir les offres fournisseurs

1. Suivez le workflow habituel pour faire valider la demande.
2. Ouvrez la section fournisseurs de la demande, sélectionnez les fournisseurs à consulter et envoyez les demandes.
3. Importez le fichier Excel de réponse ou saisissez la proforma.
4. Pour une comparaison complète, renseignez les lignes, les prix/délais demandés et les valeurs proposées pour chaque critère applicable. Les valeurs manquantes seront signalées et peuvent rendre l'offre incomplète.

L'analyse ignore les fournisseurs bloqués, les sollicitations annulées et les réponses qui ne sont pas encore reçues ou retenues.

## 4. Lancer l'analyse

1. Ouvrez `/fournisseurs/comparaison/{idDeLaDemande}`.
2. Cochez au moins un critère proposé pour cette demande.
3. Cliquez sur **Analyser les critères sélectionnés**.
4. Consultez le rang, le score, la justification et l'analyse de chaque critère. Vérifiez les avertissements et les données de la proforma avant de prendre une décision.

Une analyse déjà effectuée est conservée et peut être consultée de nouveau. Dans le formulaire de création manuelle d'un bon de commande, sélectionner un fournisseur affiche son évaluation issue de la dernière analyse disponible pour la demande. Si aucune analyse n'existe, le formulaire propose un lien vers la comparaison.

## Vérifications rapides

- **Aucun critère sur l'écran de comparaison** : ajoutez au moins un critère avec une valeur à une ligne de la demande, puis enregistrez-la.
- **Aucune offre à comparer** : envoyez les demandes fournisseurs et recevez au moins une réponse exploitable.
- **Offre signalée incomplète** : vérifiez que le fournisseur a répondu pour toutes les lignes et tous les critères comparés.
- **Erreur de configuration Groq** : vérifiez que `GROQ_API_KEY` est présent dans l'environnement du processus qui exécute Spring Boot.
- **Échec de mise en stock à la réception** : la validation du mouvement d'entrée requiert un rôle autorisé par `MouvementService` (administrateur ou gestionnaire).

## Références dans le code

- Création de la demande et liaison des critères : [DemandeAchatController.java](src/main/java/entreprise/si/controller/DemandeAchatController.java), [demandes-achat/form.html](src/main/resources/templates/demandes-achat/form.html)
- Chargement des critères et des réponses à comparer : [FournisseurComparaisonDataService.java](src/main/java/entreprise/si/service/FournisseurComparaisonDataService.java)
- Analyse et validation de la réponse Groq : [FournisseurComparaisonIAService.java](src/main/java/entreprise/si/service/FournisseurComparaisonIAService.java), [GroqComparaisonService.java](src/main/java/entreprise/si/ia/GroqComparaisonService.java)
- Règles données au modèle : [regleComparaison.txt](ia/resources/regleComparaison.txt)
- Configuration de l'application : [application.properties](src/main/resources/application.properties)
