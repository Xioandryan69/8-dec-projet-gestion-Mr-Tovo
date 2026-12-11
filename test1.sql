BEGIN;

-- Donnees de test pour la facturation (flux: DA -> BC -> BL -> BR(CONFORME) -> Facture)
-- Prerequis: roles/utilisateurs/departements/produits existent (ex: via data.sql/test.sql)

INSERT INTO fournisseurs (id, nom, email, telephone, adresse, ville_id, statut_risque)
VALUES (1, 'Fournisseur Test', 'fournisseur.test@example.com', '0340000000', 'Adresse test', 1, 'NORMAL')
ON CONFLICT (id) DO NOTHING;

-- Demande d'achat validee
INSERT INTO demandes_achat (id, date_demande, motif, statut, id_departement, utilisateur_id)
VALUES (1, NOW(), 'Besoin test facturation', 'VALIDEE', 1, 1)
ON CONFLICT (id) DO NOTHING;

INSERT INTO details_demande_achat (id, id_demande_achat, id_produit, quantite)
VALUES (1, 1, 1, 5)
ON CONFLICT (id) DO NOTHING;

INSERT INTO fournisseur_demandes (id, reference, id_demande_achat, id_fournisseur, statut, date_envoi)
VALUES (1, 'FD-TEST-001', 1, 1, 'REPONDU', NOW())
ON CONFLICT (id) DO NOTHING;

INSERT INTO fournisseur_reponses (id, id_fournisseur_demande, date_reponse, statut, montant_total)
VALUES (1, 1, NOW(), 'RETENUE', 500000.00)
ON CONFLICT (id) DO NOTHING;

INSERT INTO details_fournisseur_reponse (id, id_fournisseur_reponse, id_detail_demande_achat, statut, quantite_proposee, prix_unitaire, delai_livraison_jours, prix_livraison)
VALUES (1, 1, 1, 'RETENU', 5, 100000.00, 3, 0)
ON CONFLICT (id) DO NOTHING;

-- Bon de commande
INSERT INTO bons_commande (id, id_demande_achat, id_fournisseur_reponse, id_fournisseur, id_departement, utilisateur_id, date_commande, montant_total, statut, observation)
VALUES (1, 1, 1, 1, 1, 1, CURRENT_DATE, 500000.00, 'LIVRE', 'BC test facturation')
ON CONFLICT (id) DO NOTHING;

INSERT INTO details_bon_commande (id, id_bon_commande, id_produit, quantite_commandee, prix_unitaire)
VALUES (1, 1, 1, 5, 100000.00)
ON CONFLICT (id) DO NOTHING;

-- Bon de livraison (VALIDE)
INSERT INTO bons_livraison (id, reference, id_bon_commande, utilisateur_id, date_livraison, statut, observation)
VALUES (1, 'BL-TEST-001', 1, 1, CURRENT_DATE, 'VALIDE', 'BL test facturation')
ON CONFLICT (id) DO NOTHING;

INSERT INTO details_bon_livraison (id, id_bon_livraison, id_detail_bon_commande, id_produit, quantite_livree)
VALUES (1, 1, 1, 1, 5)
ON CONFLICT (id) DO NOTHING;

-- Bon de reception (CONFORME) - deja valide (simule)
INSERT INTO bons_reception (id, id_bon_livraison, id_fournisseur, utilisateur_id, date_arrive, motif_general, statut)
VALUES (1, 1, 1, 1, CURRENT_DATE, NULL, 'CONFORME')
ON CONFLICT (id) DO NOTHING;

INSERT INTO details_bon_reception (id, id_bon_reception, id_produit, quantite_recu, motif_detail)
VALUES (1, 1, 1, 5, NULL)
ON CONFLICT (id) DO NOTHING;

-- Optionnel: exemple facture brouillon (peut etre creee aussi via UI)
-- INSERT INTO factures (id, reference, id_bon_commande, id_bon_livraison, id_fournisseur, utilisateur_id, date_facture, date_echeance, montant_ht, tva, montant_ttc, statut, observation)
-- VALUES (1, 'FAC-TEST-001', 1, 1, 1, 1, CURRENT_DATE, CURRENT_DATE + INTERVAL '30 days', 500000.00, 0.00, 500000.00, 'BROUILLON', 'Facture test')
-- ON CONFLICT (id) DO NOTHING;
-- INSERT INTO details_facture (id, id_facture, id_produit, quantite_facturee, prix_unitaire)
-- VALUES (1, 1, 1, 5, 100000.00)
-- ON CONFLICT (id) DO NOTHING;

-- Ajuster les sequences (PostgreSQL) pour eviter conflits sur prochains inserts
SELECT setval(pg_get_serial_sequence('fournisseurs','id'), COALESCE((SELECT MAX(id) FROM fournisseurs), 1));
SELECT setval(pg_get_serial_sequence('demandes_achat','id'), COALESCE((SELECT MAX(id) FROM demandes_achat), 1));
SELECT setval(pg_get_serial_sequence('details_demande_achat','id'), COALESCE((SELECT MAX(id) FROM details_demande_achat), 1));
SELECT setval(pg_get_serial_sequence('fournisseur_demandes','id'), COALESCE((SELECT MAX(id) FROM fournisseur_demandes), 1));
SELECT setval(pg_get_serial_sequence('fournisseur_reponses','id'), COALESCE((SELECT MAX(id) FROM fournisseur_reponses), 1));
SELECT setval(pg_get_serial_sequence('details_fournisseur_reponse','id'), COALESCE((SELECT MAX(id) FROM details_fournisseur_reponse), 1));
SELECT setval(pg_get_serial_sequence('bons_commande','id'), COALESCE((SELECT MAX(id) FROM bons_commande), 1));
SELECT setval(pg_get_serial_sequence('details_bon_commande','id'), COALESCE((SELECT MAX(id) FROM details_bon_commande), 1));
SELECT setval(pg_get_serial_sequence('bons_livraison','id'), COALESCE((SELECT MAX(id) FROM bons_livraison), 1));
SELECT setval(pg_get_serial_sequence('details_bon_livraison','id'), COALESCE((SELECT MAX(id) FROM details_bon_livraison), 1));
SELECT setval(pg_get_serial_sequence('bons_reception','id'), COALESCE((SELECT MAX(id) FROM bons_reception), 1));
SELECT setval(pg_get_serial_sequence('details_bon_reception','id'), COALESCE((SELECT MAX(id) FROM details_bon_reception), 1));

COMMIT;
