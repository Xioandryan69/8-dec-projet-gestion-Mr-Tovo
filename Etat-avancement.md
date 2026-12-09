
## 1. État d'avancement par Module

### Module 1 : Administration & Référentiels Géographiques — [OK - CRÉÉ]

- [X] Gestion des Rôles (`roles` -> `/roles`)
- [X] Gestion des Utilisateurs & Statuts (`utilisateurs` -> `/utilisateurs`, `/statuts-utilisateurs`)
- [X] Référentiel Provinces & Villes (`provinces` -> `/provinces`, `villes` -> `/villes`)

### Module 2 : Ressources Humaines (RH) — [OK - CRÉÉ]

- [X] Gestion des Employés & Statuts (`employes` -> `/employes`, `/statuts-employes`)
- [X] Gestion des Départements & Managers (`departements` -> `/departements`)

### Module 3 : Catalogue & Gestion de Stock — [OK - CRÉÉ / EN COURS D'INTÉGRATION]

- [X] Catégories & Produits (`categories` -> `/categories`, `produits` -> `/produits`)
- [X] État des Stocks par Département & Seuil minimum (`stocks` -> `/stocks`)
- [X] Mouvements de Stock Entrée/Sortie (`mouvements` -> `/mouvements`, `details-mouvements`)
- [X] Inventaires Physiques & Calcul d'écarts (`inventaires` -> `/inventaires`, `details-inventaires`)
- [X] Traçabilité & Historique (`historiques` -> `/historiques`)
- [ ] **En cours** : Liaison automatique `Validation Besoin` -> `Mouvement SORTIE`
- [ ] **En cours** : Liaison automatique `Bon de Réception Conforme` -> `Mouvement ENTREE`
- [ ] **En cours** : Alertes automatiques quand `quantite <= stock_minimum`

### Module 4 : Expressions de Besoins — [À CRÉER]

- [ ] Entités & Repositories (`Besoin`, `DetailBesoin`)
- [ ] Contrôleur & Vues `/besoins` (création, vérification stock, validation gestionnaire)

### Module 5 : Fournisseurs & Critères de Sélection — [À CRÉER]

- [ ] Entités & Repositories (`Fournisseur`, `FournisseurProduit`)
- [ ] Contrôleur & Vues `/fournisseurs` (critères *Mora* : prix catalogue, *Akaiky* : ville/distance km, délais, paiement)

### Module 6 : Achats, Proformas & Commandes — [À CRÉER]

- [ ] Demandes d'Achat (`/demandes-achat`)
- [ ] Demandes de Proforma par Email SMTP (`JavaMailSender`) & Saisie des offres (`/proformas`)
- [ ] Comparateur multicritères & Choix fournisseur (`/proformas/comparatif`)
- [ ] Bons de Commande (`/bons-commande`)

### Module 7 : Réception, Litiges (PBM) & Facturation — [À CRÉER]

- [ ] Bons de Réception & Contrôle BL (`/bons-reception`)
- [ ] Branche `PBM` : Bons de Retour & Email de réclamation fournisseur (`/bons-retour`)
- [ ] Branche `V` : Factures fournisseurs, contrôle 3 voies & suivi des paiements (`/factures`)

---

## 2. Checklist des Actions par Rôle & par Page

### Rôle : ADMIN (Administrateur Système)

- [ ] `/roles` : Créer et configurer les profils (`ADMIN`, `RH`, `MANAGER`, `GESTIONNAIRE_STOCK`, `ACHETEUR`, `COMPTABLE`).
- [ ] `/utilisateurs` : Créer les comptes utilisateurs, assigner les rôles et activer/désactiver les accès.
- [ ] `/provinces` & `/villes` : Maintenir le référentiel géographique (utilisé pour le calcul de proximité fournisseur).
- [ ] `/categories` & `/produits` : Valider le catalogue global des articles et leurs statuts actifs.

### Rôle : RH (Ressources Humaines)

- [ ] `/employes` : Enregistrer les nouveaux collaborateurs (matricule, état civil, date d'embauche, statut).
- [ ] `/employes` : Associer chaque employé à son compte `Utilisateur` pour tracer ses actions dans le SI.
- [ ] `/departements` : Créer les départements/services et désigner le `Manager` responsable de chaque département.
- [ ] `/statuts-employes` : Mettre à jour les situations administratives (Actif, Congé, Suspendu, Démissionnaire).

### Rôle : MANAGER (Chef de Département)

- [ ] `/besoins/new` : Saisir les expressions de besoins de son département (produits, quantités, date souhaitée, urgence).
- [ ] `/besoins` : Valider ou rejeter les demandes soumises par les employés de son équipe avant transmission au stock.
- [ ] `/stocks` : Consulter la disponibilité des articles affectés à son département.
- [ ] `/inventaires` : Superviser et valider les inventaires périodiques de son département.

### Rôle : GESTIONNAIRE DE STOCK / MAGASINIER

- [ ] `/stocks` : Surveiller les alertes de stock minimum et ajuster les seuils d'alerte (`stock_minimum`).
- [ ] `/besoins` : Traiter les besoins validés : servir depuis le stock si disponible (`VALIDE_STOCK`) ou basculer en Demande d'Achat (`A_ACHETER`).
- [ ] `/mouvements` : Enregistrer et valider les entrées et sorties physiques de marchandises.
- [ ] `/bons-reception/new` : Contrôler les livraisons fournisseurs face au Bon de Commande et au BL papier.
- [ ] `/bons-retour/new` : Déclarer les anomalies (`PBM` : quantité manquante, produit défectueux) et isoler les articles à retourner.
- [ ] `/inventaires` : Réaliser le comptage physique et justifier les écarts entre stock théorique et physique.

### Rôle : ACHETEUR / RESPONSABLE APPROVISIONNEMENT

- [ ] `/fournisseurs` : Référencer les fournisseurs, mettre à jour leurs tarifs (*mora*), distances (*akaiky*) et conditions de paiement.
- [ ] `/demandes-achat` : Consolider les besoins en rupture de stock et lancer les consultations.
- [ ] `/proformas` : Envoyer les demandes de devis par email aux fournisseurs présélectionnés et saisir leurs réponses.
- [ ] `/proformas/comparatif` : Comparer les offres reçues selon les critères et sélectionner le fournisseur gagnant.
- [ ] `/bons-commande` : Émettre le Bon de Commande officiel et suivre les délais de livraison.
- [ ] `/bons-retour` : Envoyer les emails de réclamation aux fournisseurs en cas de litige et négocier un avoir ou un remplacement.

### Rôle : COMPTABLE / FINANCE

- [ ] `/factures` : Enregistrer les factures fournisseurs reçues.
- [ ] `/factures` : Effectuer le contrôle 3 voies (Bon de Commande + Bon de Réception conforme + Facture, déduction faite des Bons de Retour).
- [ ] `/factures` : Filtrer les factures par fournisseur, statut ou date d'échéance et valider les paiements (`PAYEE`).
