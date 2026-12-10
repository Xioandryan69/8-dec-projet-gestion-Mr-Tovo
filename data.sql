INSERT INTO roles (id, libelle)
VALUES
    (1, 'ADMINISTRATEUR'),
    (2, 'UTILISATEUR')
ON CONFLICT (libelle) DO NOTHING;

INSERT INTO roles (libelle)
VALUES ('GESTIONNAIRE')
ON CONFLICT (libelle) DO NOTHING;

INSERT INTO statuts_utilisateurs (id, libelle)
VALUES
    (1, 'ACTIF'),
    (2, 'INACTIF')
ON CONFLICT (libelle) DO NOTHING;

INSERT INTO utilisateurs (id, login, mot_de_passe, role_id, statut_id)
VALUES
    (1, 'admin', 'admin123', 1, 1),
    (2, 'gestionnaire', 'gestionnaire',
        (SELECT id FROM roles WHERE libelle = 'GESTIONNAIRE'), 1),
    (3, 'achat', 'achat', 2, 1)
ON CONFLICT (login) DO UPDATE
SET mot_de_passe = EXCLUDED.mot_de_passe,
    role_id = EXCLUDED.role_id,
    statut_id = EXCLUDED.statut_id;

INSERT INTO provinces (id, libelle)
VALUES (1, 'Analamanga')
ON CONFLICT DO NOTHING;

INSERT INTO villes (id, libelle, province_id)
VALUES (1, 'Antananarivo', 1)
ON CONFLICT DO NOTHING;

INSERT INTO departements (id, code, libelle, ville_id)
VALUES
    (1, 'INFO', 'Informatique', 1),
    (2, 'RH', 'Ressources Humaines', 1),
    (3, 'COMPTA', 'Comptabilite', 1),
    (4, 'LOG', 'Logistique', 1)
ON CONFLICT DO NOTHING;

INSERT INTO categories (id, libelle, description, statut)
VALUES
    (1, 'Informatique', 'Materiel et logiciels informatiques', TRUE),
    (2, 'Accessoires', 'Souris, claviers et accessoires', TRUE),
    (3, 'Fournitures', 'Papier et fournitures de bureau', TRUE),
    (4, 'Mobilier', 'Bureaux, chaises et armoires', FALSE)
ON CONFLICT DO NOTHING;

INSERT INTO produits (id, libelle, description, id_categorie, statut)
VALUES
    (1, 'Ordinateur portable HP', 'PC portable de demonstration', 1, TRUE),
    (2, 'Souris sans fil Logitech', 'Souris sans fil USB', 2, TRUE),
    (3, 'Ramette papier A4', 'Papier blanc format A4', 3, TRUE),
    (4, 'Imprimante Canon LBP', 'Imprimante laser monochrome', 1, TRUE),
    (5, 'Clavier mecanique', 'Clavier USB', 2, TRUE)
ON CONFLICT DO NOTHING;

INSERT INTO mouvements (id, reference, type, motif, statut, id_departement)
VALUES
    (1, 'MVT-TEST-001', 'ENTREE', 'Reception de materiel informatique', 'BROUILLON', 1),
    (2, 'MVT-TEST-002', 'SORTIE', 'Distribution de fournitures', 'VALIDE', 4),
    (3, 'MVT-TEST-003', 'TRANSFERT', 'Transfert entre services', 'ANNULE', 3)
ON CONFLICT DO NOTHING;

INSERT INTO details_mouvements (id, id_mouvement, id_produit, quantite)
VALUES
    (1, 1, 1, 5),
    (2, 1, 2, 10),
    (3, 2, 3, 20),
    (4, 3, 4, 1)
ON CONFLICT DO NOTHING;

INSERT INTO stocks (id_produit, id_departement, quantite, stock_minimum)
VALUES
    (1, 1, 2, 5),
    (2, 1, 12, 5),
    (3, 4, 3, 10),
    (4, 3, 1, 3),
    (5, 2, 8, 4)
ON CONFLICT (id_produit, id_departement) DO UPDATE
SET quantite = EXCLUDED.quantite,
    stock_minimum = EXCLUDED.stock_minimum;

INSERT INTO criteres (libelle)
VALUES
    ('Prix'),
    ('Délai de livraison'),
    ('Fiabilité'),
    ('Qualité'),
    ('Garantie')
ON CONFLICT (libelle) DO NOTHING;

SELECT setval(pg_get_serial_sequence('roles', 'id'), (SELECT MAX(id) FROM roles));
SELECT setval(pg_get_serial_sequence('statuts_utilisateurs', 'id'), (SELECT MAX(id) FROM statuts_utilisateurs));
SELECT setval(pg_get_serial_sequence('utilisateurs', 'id'), (SELECT MAX(id) FROM utilisateurs));
SELECT setval(pg_get_serial_sequence('provinces', 'id'), (SELECT MAX(id) FROM provinces));
SELECT setval(pg_get_serial_sequence('villes', 'id'), (SELECT MAX(id) FROM villes));
SELECT setval(pg_get_serial_sequence('departements', 'id'), (SELECT MAX(id) FROM departements));
SELECT setval(pg_get_serial_sequence('categories', 'id'), (SELECT MAX(id) FROM categories));
SELECT setval(pg_get_serial_sequence('produits', 'id'), (SELECT MAX(id) FROM produits));
SELECT setval(pg_get_serial_sequence('mouvements', 'id'), (SELECT MAX(id) FROM mouvements));
SELECT setval(pg_get_serial_sequence('details_mouvements', 'id'), (SELECT MAX(id) FROM details_mouvements));
SELECT setval(pg_get_serial_sequence('stocks', 'id'), (SELECT MAX(id) FROM stocks));
SELECT setval(pg_get_serial_sequence('criteres', 'id'), (SELECT MAX(id) FROM criteres));
