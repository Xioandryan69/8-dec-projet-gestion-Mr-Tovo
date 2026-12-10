
BEGIN;

-- =====================================================
-- 1. MODULE RH : ROLES ET UTILISATEURS
-- =====================================================

INSERT INTO roles (id, libelle) VALUES
(1, 'ADMINISTRATEUR'),
(2, 'UTILISATEUR')
ON CONFLICT (libelle) DO NOTHING;

INSERT INTO statuts_utilisateurs (id, libelle) VALUES
(1, 'ACTIF'),
(2, 'INACTIF')
ON CONFLICT (libelle) DO NOTHING;

INSERT INTO utilisateurs (id, login, mot_de_passe, role_id, statut_id) VALUES
(1, 'admin', 'admin', 1, 1),
(2, 'gestionnaire', 'gestionnaire', 2, 1),
(3, 'achat', 'achat', 2, 1)
ON CONFLICT (login) DO UPDATE SET
mot_de_passe = EXCLUDED.mot_de_passe,
role_id = EXCLUDED.role_id,
statut_id = EXCLUDED.statut_id;


-- =====================================================
-- 2. STATUTS ET EMPLOYES
-- =====================================================

INSERT INTO statuts_employes (id, libelle) VALUES
(1, 'ACTIF'),
(2, 'INACTIF'),
(3, 'SUSPENDU')
ON CONFLICT (libelle) DO NOTHING;

INSERT INTO employes
(id, matricule, nom, prenom, date_naissance, email,
 telephone, utilisateur_id, statut_id, date_embauche)
VALUES
(1, 'EMP001', 'RAKOTO', 'Jean', '1995-05-10',
 'jean@example.com', '0341111111', 1, 1, '2024-01-10'),

(2, 'EMP002', 'RABE', 'Marie', '1998-08-15',
 'marie@example.com', '0342222222', 2, 1, '2024-02-15'),

(3, 'EMP003', 'ANDRIAM', 'Paul', '2000-03-20',
 'paul@example.com', '0343333333', 3, 1, '2024-03-01')

ON CONFLICT (matricule) DO UPDATE SET
nom = EXCLUDED.nom,
prenom = EXCLUDED.prenom,
email = EXCLUDED.email,
telephone = EXCLUDED.telephone,
utilisateur_id = EXCLUDED.utilisateur_id,
statut_id = EXCLUDED.statut_id,
date_embauche = EXCLUDED.date_embauche;


-- =====================================================
-- 3. LOCALISATION
-- =====================================================

INSERT INTO provinces (id, libelle) VALUES
(1, 'Analamanga')
ON CONFLICT (libelle) DO NOTHING;

INSERT INTO villes (id, libelle, province_id) VALUES
(1, 'Antananarivo', 1)
ON CONFLICT (libelle, province_id) DO NOTHING;


-- =====================================================
-- 4. DEPARTEMENTS
-- =====================================================

INSERT INTO departements
(id, code, libelle, ville_id, manager_id, actif)
VALUES
(1, 'INFO', 'Informatique', 1, 2, TRUE),
(2, 'RH', 'Ressources Humaines', 1, 2, TRUE),
(3, 'COMPTA', 'Comptabilite', 1, 2, TRUE),
(4, 'LOG', 'Logistique', 1, 2, TRUE)
ON CONFLICT (code) DO UPDATE SET
libelle = EXCLUDED.libelle,
ville_id = EXCLUDED.ville_id,
manager_id = EXCLUDED.manager_id,
actif = EXCLUDED.actif;


-- =====================================================
-- 5. MODULE STOCK : CATEGORIES
-- =====================================================

INSERT INTO categories (id, libelle, description, statut) VALUES
(1, 'Informatique', 'Materiel et logiciels informatiques', TRUE),
(2, 'Accessoires', 'Souris, claviers et accessoires', TRUE),
(3, 'Fournitures', 'Papier et fournitures de bureau', TRUE),
(4, 'Mobilier', 'Bureaux, chaises et armoires', FALSE)
ON CONFLICT DO NOTHING;


-- =====================================================
-- 6. PRODUITS
-- =====================================================

INSERT INTO produits
(id, libelle, description, id_categorie, statut)
VALUES
(1, 'Ordinateur portable HP', 'PC portable de demonstration', 1, TRUE),
(2, 'Souris sans fil Logitech', 'Souris sans fil USB', 2, TRUE),
(3, 'Ramette papier A4', 'Papier blanc format A4', 3, TRUE),
(4, 'Imprimante Canon LBP', 'Imprimante laser monochrome', 1, TRUE),
(5, 'Clavier mecanique', 'Clavier USB', 2, TRUE)
ON CONFLICT DO NOTHING;


-- =====================================================
-- 7. MOUVEMENTS
-- =====================================================

INSERT INTO mouvements
(id, reference, type, motif, statut, id_departement, utilisateur_id)
VALUES
(1, 'MVT-TEST-001', 'ENTREE',
 'Reception de materiel informatique', 'BROUILLON', 1, 1),

(2, 'MVT-TEST-002', 'SORTIE',
 'Distribution de fournitures', 'VALIDE', 4, 2),

(3, 'MVT-TEST-003', 'TRANSFERT',
 'Transfert entre services', 'ANNULE', 3, 3)
ON CONFLICT (reference) DO NOTHING;


-- =====================================================
-- 8. DETAILS DES MOUVEMENTS
-- =====================================================

INSERT INTO details_mouvements
(id, id_mouvement, id_produit, quantite)
VALUES
(1, 1, 1, 5),
(2, 1, 2, 10),
(3, 2, 3, 20),
(4, 3, 4, 1)
ON CONFLICT (id_mouvement, id_produit) DO NOTHING;


-- =====================================================
-- 9. STOCKS
-- =====================================================

INSERT INTO stocks
(id, id_produit, id_departement, quantite, stock_minimum)
VALUES
(1, 1, 1, 2, 5),
(2, 2, 1, 12, 5),
(3, 3, 4, 3, 10),
(4, 4, 3, 1, 3),
(5, 5, 2, 8, 4)
ON CONFLICT (id_produit, id_departement) DO UPDATE SET
quantite = EXCLUDED.quantite,
stock_minimum = EXCLUDED.stock_minimum;


-- =====================================================
-- 10. INVENTAIRES
-- =====================================================

INSERT INTO inventaires
(id, reference, id_departement, utilisateur_id, observation, statut)
VALUES
(1, 'INV-TEST-001', 1, 2,
 'Inventaire du materiel informatique', 'VALIDE'),

(2, 'INV-TEST-002', 4, 2,
 'Inventaire des fournitures', 'EN_COURS')
ON CONFLICT (reference) DO NOTHING;


-- =====================================================
-- 11. DETAILS INVENTAIRE
-- ecart est genere automatiquement par PostgreSQL
-- =====================================================

INSERT INTO details_inventaire
(id, id_inventaire, id_produit,
 quantite_theorique, quantite_physique)
VALUES
(1, 1, 1, 5, 4),
(2, 1, 2, 12, 12),
(3, 1, 4, 2, 1),
(4, 2, 3, 10, 8),
(5, 2, 5, 8, 8)
ON CONFLICT (id_inventaire, id_produit) DO NOTHING;


-- =====================================================
-- 12. HISTORIQUES
-- =====================================================

INSERT INTO historiques
(id, id_mouvement, id_produit, id_departement,
 utilisateur_id, type_mouvement, quantite,
 ancienne_quantite, nouvelle_quantite, motif)
VALUES
(1, 1, 1, 1, 1, 'ENTREE', 5, 0, 5,
 'Reception de materiel informatique'),

(2, 1, 2, 1, 1, 'ENTREE', 10, 2, 12,
 'Reception de souris'),

(3, 2, 3, 4, 2, 'SORTIE', 20, 23, 3,
 'Distribution de fournitures'),

(4, 3, 4, 3, 3, 'TRANSFERT', 1, 2, 1,
 'Transfert entre services')
ON CONFLICT DO NOTHING;


-- =====================================================
-- 13. CRITERES FOURNISSEURS
-- =====================================================

INSERT INTO criteres (id, libelle) VALUES
(1, 'Prix'),
(2, 'Délai de livraison'),
(3, 'Fiabilité'),
(4, 'Qualité'),
(5, 'Garantie')
ON CONFLICT (libelle) DO NOTHING;


-- =====================================================
-- 14. VILLE DE TEST POUR LES FOURNISSEURS
-- =====================================================

INSERT INTO provinces (id, libelle)
VALUES (2, 'TEST - Vakinankaratra')
ON CONFLICT (libelle) DO NOTHING;

INSERT INTO villes (id, libelle, province_id)
VALUES (2, 'TEST - Antsirabe', 2)
ON CONFLICT (libelle, province_id) DO NOTHING;


-- =====================================================
-- 15. FOURNISSEURS
-- =====================================================

INSERT INTO fournisseurs
(id, nom, email, telephone, adresse, ville_id, statut_risque)
VALUES
(1, 'TEST - Fournisseur local',
 'test.local@example.test', '0340000001',
 'Adresse de test', 1, 'NORMAL'),

(2, 'TEST - Fournisseur a risque',
 'test.risque@example.test', '0340000002',
 'Adresse de test', 2, 'A_RISQUE'),

(3, 'TEST - Sans reponse',
 'test.sans-reponse@example.test', NULL,
 NULL, 1, 'NORMAL'),

(4, 'TEST - Fournisseur bloque',
 'test.bloque@example.test', NULL,
 NULL, 1, 'BLOQUE'),

(5, 'TEST - Offre partielle',
 'test.partiel@example.test', NULL,
 NULL, 1, 'NORMAL')

ON CONFLICT (email) DO UPDATE SET
nom = EXCLUDED.nom,
telephone = EXCLUDED.telephone,
adresse = EXCLUDED.adresse,
ville_id = EXCLUDED.ville_id,
statut_risque = EXCLUDED.statut_risque;


-- =====================================================
-- 16. CATEGORIES DES FOURNISSEURS
-- =====================================================

INSERT INTO categorie_fournisseurs (fournisseurs_id, categorie_id)
SELECT f.id, c.categorie_id
FROM (
    VALUES
    (1, 1), (1, 2),
    (2, 1), (2, 2),
    (5, 1), (5, 2)
) AS c(fournisseur_id, categorie_id)
JOIN fournisseurs f ON f.id = c.fournisseur_id
WHERE NOT EXISTS (
    SELECT 1
    FROM categorie_fournisseurs cf
    WHERE cf.fournisseurs_id = f.id
    AND cf.categorie_id = c.categorie_id
);


-- =====================================================
-- 17. DEMANDES D'ACHAT
-- =====================================================

INSERT INTO demandes_achat
(id, motif, statut, id_departement, utilisateur_id)
VALUES
(1, 'TEST FOURNISSEURS - COMPARAISON',
 'EN_EVALUATION', 1, 3)
ON CONFLICT DO NOTHING;


-- =====================================================
-- 18. DETAILS DES DEMANDES D'ACHAT
-- =====================================================

INSERT INTO details_demande_achat
(id, id_demande_achat, id_produit, quantite)
VALUES
(1, 1, 1, 2),
(2, 1, 2, 5)
ON CONFLICT (id_demande_achat, id_produit) DO NOTHING;


-- =====================================================
-- 19. CRITERES PAR LIGNE DE DEMANDE
-- =====================================================

INSERT INTO demande_achat_criteres
(id, id_detail_demande_achat, id_critere, valeur)
VALUES
(1, 1, 1, 'Budget test'),
(2, 1, 2, '10 jours'),
(3, 2, 1, 'Budget test'),
(4, 2, 2, '7 jours')
ON CONFLICT (id_detail_demande_achat, id_critere)
DO UPDATE SET valeur = EXCLUDED.valeur;


-- =====================================================
-- 20. DEMANDES ENVOYEES AUX FOURNISSEURS
-- =====================================================

INSERT INTO fournisseur_demandes
(id, reference, id_demande_achat, id_fournisseur, statut)
VALUES
(1, 'TEST-FOURN-LOCAL', 1, 1, 'REPONDU'),
(2, 'TEST-FOURN-RISQUE', 1, 2, 'REPONDU'),
(3, 'TEST-FOURN-SANS-REPONSE', 1, 3, 'ENVOYEE'),
(4, 'TEST-FOURN-BLOQUE', 1, 4, 'ENVOYEE'),
(5, 'TEST-FOURN-PARTIEL', 1, 5, 'REPONDU')
ON CONFLICT (id_demande_achat, id_fournisseur)
DO UPDATE SET statut = EXCLUDED.statut;


-- =====================================================
-- 21. DETAILS DES DEMANDES FOURNISSEURS
-- =====================================================

INSERT INTO details_fournisseur_demande
(id, id_fournisseur_demande, id_detail_demande_achat, statut)
VALUES
(1, 1, 1, 'REPONDU'),
(2, 1, 2, 'REPONDU'),
(3, 2, 1, 'REPONDU'),
(4, 2, 2, 'REPONDU'),
(5, 5, 1, 'REPONDU'),
(6, 5, 2, 'REPONDU')
ON CONFLICT (id_fournisseur_demande, id_detail_demande_achat)
DO UPDATE SET statut = EXCLUDED.statut;


-- =====================================================
-- 22. REPONSES DES FOURNISSEURS
-- =====================================================

INSERT INTO fournisseur_reponses
(id, id_fournisseur_demande, statut)
VALUES
(1, 1, 'RECUE'),
(2, 2, 'RECUE'),
(3, 5, 'RECUE')
ON CONFLICT (id_fournisseur_demande)
DO UPDATE SET statut = EXCLUDED.statut;


-- =====================================================
-- 23. DETAILS DES REPONSES FOURNISSEURS
-- =====================================================

INSERT INTO details_fournisseur_reponse
(id, id_fournisseur_reponse, id_detail_demande_achat, statut)
VALUES
(1, 1, 1, 'PROPOSE'),
(2, 1, 2, 'PROPOSE'),
(3, 2, 1, 'PROPOSE'),
(4, 2, 2, 'PROPOSE'),
(5, 3, 1, 'PROPOSE')
ON CONFLICT (id_fournisseur_reponse, id_detail_demande_achat)
DO UPDATE SET statut = EXCLUDED.statut;


-- =====================================================
-- 24. CRITERES DES REPONSES FOURNISSEURS
-- =====================================================

INSERT INTO fournisseur_reponse_criteres
(id, id_detail_fournisseur_reponse, id_critere, valeur)
VALUES
-- Fournisseur local : produit 1
(1, 1, 1, '1200000'),
(2, 1, 2, '5 jours'),

-- Fournisseur local : produit 2
(3, 2, 1, '250000'),
(4, 2, 2, '3 jours'),

-- Fournisseur à risque : produit 1
(5, 3, 1, '1450000'),
(6, 3, 2, '8 jours'),

-- Fournisseur à risque : produit 2
(7, 4, 1, '300000'),
(8, 4, 2, '5 jours'),

-- Offre partielle : produit 1 seulement
(9, 5, 1, '1300000'),
(10, 5, 2, '6 jours')

ON CONFLICT (id_detail_fournisseur_reponse, id_critere)
DO UPDATE SET valeur = EXCLUDED.valeur;


-- =====================================================
-- 25. SYNCHRONISATION DES SEQUENCES
-- =====================================================

SELECT setval(pg_get_serial_sequence('roles', 'id'),
    COALESCE(MAX(id), 1), MAX(id) IS NOT NULL) FROM roles;

SELECT setval(pg_get_serial_sequence('statuts_utilisateurs', 'id'),
    COALESCE(MAX(id), 1), MAX(id) IS NOT NULL) FROM statuts_utilisateurs;

SELECT setval(pg_get_serial_sequence('utilisateurs', 'id'),
    COALESCE(MAX(id), 1), MAX(id) IS NOT NULL) FROM utilisateurs;

SELECT setval(pg_get_serial_sequence('statuts_employes', 'id'),
    COALESCE(MAX(id), 1), MAX(id) IS NOT NULL) FROM statuts_employes;

SELECT setval(pg_get_serial_sequence('employes', 'id'),
    COALESCE(MAX(id), 1), MAX(id) IS NOT NULL) FROM employes;

SELECT setval(pg_get_serial_sequence('provinces', 'id'),
    COALESCE(MAX(id), 1), MAX(id) IS NOT NULL) FROM provinces;

SELECT setval(pg_get_serial_sequence('villes', 'id'),
    COALESCE(MAX(id), 1), MAX(id) IS NOT NULL) FROM villes;

SELECT setval(pg_get_serial_sequence('departements', 'id'),
    COALESCE(MAX(id), 1), MAX(id) IS NOT NULL) FROM departements;

SELECT setval(pg_get_serial_sequence('categories', 'id'),
    COALESCE(MAX(id), 1), MAX(id) IS NOT NULL) FROM categories;

SELECT setval(pg_get_serial_sequence('produits', 'id'),
    COALESCE(MAX(id), 1), MAX(id) IS NOT NULL) FROM produits;

SELECT setval(pg_get_serial_sequence('stocks', 'id'),
    COALESCE(MAX(id), 1), MAX(id) IS NOT NULL) FROM stocks;

SELECT setval(pg_get_serial_sequence('mouvements', 'id'),
    COALESCE(MAX(id), 1), MAX(id) IS NOT NULL) FROM mouvements;

SELECT setval(pg_get_serial_sequence('details_mouvements', 'id'),
    COALESCE(MAX(id), 1), MAX(id) IS NOT NULL) FROM details_mouvements;

SELECT setval(pg_get_serial_sequence('inventaires', 'id'),
    COALESCE(MAX(id), 1), MAX(id) IS NOT NULL) FROM inventaires;

SELECT setval(pg_get_serial_sequence('details_inventaire', 'id'),
    COALESCE(MAX(id), 1), MAX(id) IS NOT NULL) FROM details_inventaire;

SELECT setval(pg_get_serial_sequence('historiques', 'id'),
    COALESCE(MAX(id), 1), MAX(id) IS NOT NULL) FROM historiques;

SELECT setval(pg_get_serial_sequence('fournisseurs', 'id'),
    COALESCE(MAX(id), 1), MAX(id) IS NOT NULL) FROM fournisseurs;

SELECT setval(pg_get_serial_sequence('categorie_fournisseurs', 'id'),
    COALESCE(MAX(id), 1), MAX(id) IS NOT NULL) FROM categorie_fournisseurs;

SELECT setval(pg_get_serial_sequence('criteres', 'id'),
    COALESCE(MAX(id), 1), MAX(id) IS NOT NULL) FROM criteres;

SELECT setval(pg_get_serial_sequence('demandes_achat', 'id'),
    COALESCE(MAX(id), 1), MAX(id) IS NOT NULL) FROM demandes_achat;

SELECT setval(pg_get_serial_sequence('details_demande_achat', 'id'),
    COALESCE(MAX(id), 1), MAX(id) IS NOT NULL) FROM details_demande_achat;

SELECT setval(pg_get_serial_sequence('demande_achat_criteres', 'id'),
    COALESCE(MAX(id), 1), MAX(id) IS NOT NULL) FROM demande_achat_criteres;

SELECT setval(pg_get_serial_sequence('fournisseur_demandes', 'id'),
    COALESCE(MAX(id), 1), MAX(id) IS NOT NULL) FROM fournisseur_demandes;

SELECT setval(pg_get_serial_sequence('details_fournisseur_demande', 'id'),
    COALESCE(MAX(id), 1), MAX(id) IS NOT NULL) FROM details_fournisseur_demande;

SELECT setval(pg_get_serial_sequence('fournisseur_reponses', 'id'),
    COALESCE(MAX(id), 1), MAX(id) IS NOT NULL) FROM fournisseur_reponses;

SELECT setval(pg_get_serial_sequence('details_fournisseur_reponse', 'id'),
    COALESCE(MAX(id), 1), MAX(id) IS NOT NULL) FROM details_fournisseur_reponse;

SELECT setval(pg_get_serial_sequence('fournisseur_reponse_criteres', 'id'),
    COALESCE(MAX(id), 1), MAX(id) IS NOT NULL) FROM fournisseur_reponse_criteres;

COMMIT;
