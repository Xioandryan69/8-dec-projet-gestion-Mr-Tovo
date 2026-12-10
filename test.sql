-- Donnees de demonstration pour le module fournisseurs.
-- Executer apres table.sql et data.sql dans la base PostgreSQL du projet.
BEGIN;

DO $$
DECLARE
    v_province_id INTEGER;
    v_city_test_id INTEGER;
    v_supplier_local_id INTEGER;
    v_supplier_risk_id INTEGER;
    v_supplier_silent_id INTEGER;
    v_supplier_blocked_id INTEGER;
    v_supplier_partial_id INTEGER;
    v_demand_id INTEGER;
    v_line_one_id INTEGER;
    v_line_two_id INTEGER;
    v_price_criterion_id INTEGER;
    v_delay_criterion_id INTEGER;
    v_fd_local_id INTEGER;
    v_fd_risk_id INTEGER;
    v_fd_silent_id INTEGER;
    v_fd_blocked_id INTEGER;
    v_fd_partial_id INTEGER;
    v_response_local_id INTEGER;
    v_response_risk_id INTEGER;
    v_response_partial_id INTEGER;
    v_offer RECORD;
    v_line RECORD;
    v_reply_line_id INTEGER;
    v_price_value VARCHAR(255);
    v_delay_value VARCHAR(255);
BEGIN
    IF NOT EXISTS (SELECT 1 FROM utilisateurs WHERE id = 3)
       OR NOT EXISTS (SELECT 1 FROM departements WHERE id = 1)
       OR NOT EXISTS (SELECT 1 FROM produits WHERE id IN (1, 2))
       OR NOT EXISTS (SELECT 1 FROM categories WHERE id IN (1, 2)) THEN
        RAISE EXCEPTION 'Executez data.sql avant test.sql : les donnees de reference manquent.';
    END IF;

    INSERT INTO provinces (libelle)
    VALUES ('TEST - Vakinankaratra')
    ON CONFLICT (libelle) DO NOTHING;
    SELECT id INTO v_province_id
    FROM provinces
    WHERE libelle = 'TEST - Vakinankaratra';

    INSERT INTO villes (libelle, province_id)
    VALUES ('TEST - Antsirabe', v_province_id)
    ON CONFLICT (libelle, province_id) DO NOTHING;
    SELECT id INTO v_city_test_id
    FROM villes
    WHERE libelle = 'TEST - Antsirabe'
      AND province_id = v_province_id;

    INSERT INTO fournisseurs (nom, email, telephone, adresse, ville_id, statut_risque)
    VALUES ('TEST - Fournisseur local', 'test.local@example.test', '0340000001',
            'Adresse de test', 1, 'NORMAL')
    ON CONFLICT (email) DO UPDATE SET nom = EXCLUDED.nom, ville_id = EXCLUDED.ville_id,
        statut_risque = EXCLUDED.statut_risque
    RETURNING id INTO v_supplier_local_id;

    INSERT INTO fournisseurs (nom, email, telephone, adresse, ville_id, statut_risque)
    VALUES ('TEST - Fournisseur a risque', 'test.risque@example.test', '0340000002',
            'Adresse de test', v_city_test_id, 'A_RISQUE')
    ON CONFLICT (email) DO UPDATE SET nom = EXCLUDED.nom, ville_id = EXCLUDED.ville_id,
        statut_risque = EXCLUDED.statut_risque
    RETURNING id INTO v_supplier_risk_id;

    INSERT INTO fournisseurs (nom, email, ville_id, statut_risque)
    VALUES ('TEST - Sans reponse', 'test.sans-reponse@example.test', 1, 'NORMAL')
    ON CONFLICT (email) DO UPDATE SET nom = EXCLUDED.nom, ville_id = EXCLUDED.ville_id,
        statut_risque = EXCLUDED.statut_risque
    RETURNING id INTO v_supplier_silent_id;

    INSERT INTO fournisseurs (nom, email, ville_id, statut_risque)
    VALUES ('TEST - Fournisseur bloque', 'test.bloque@example.test', 1, 'BLOQUE')
    ON CONFLICT (email) DO UPDATE SET nom = EXCLUDED.nom, ville_id = EXCLUDED.ville_id,
        statut_risque = EXCLUDED.statut_risque
    RETURNING id INTO v_supplier_blocked_id;

    INSERT INTO fournisseurs (nom, email, ville_id, statut_risque)
    VALUES ('TEST - Offre partielle', 'test.partiel@example.test', 1, 'NORMAL')
    ON CONFLICT (email) DO UPDATE SET nom = EXCLUDED.nom, ville_id = EXCLUDED.ville_id,
        statut_risque = EXCLUDED.statut_risque
    RETURNING id INTO v_supplier_partial_id;

    INSERT INTO categorie_fournisseurs (fournisseurs_id, categorie_id)
    SELECT fournisseur_id, categorie_id
    FROM (VALUES
        (v_supplier_local_id, 1), (v_supplier_local_id, 2),
        (v_supplier_risk_id, 1), (v_supplier_risk_id, 2),
        (v_supplier_partial_id, 1), (v_supplier_partial_id, 2)
    ) AS associations(fournisseur_id, categorie_id)
    WHERE NOT EXISTS (
        SELECT 1 FROM categorie_fournisseurs cf
        WHERE cf.fournisseurs_id = associations.fournisseur_id
          AND cf.categorie_id = associations.categorie_id
    );

    SELECT id INTO v_demand_id
    FROM demandes_achat
    WHERE motif = 'TEST FOURNISSEURS - COMPARAISON'
    ORDER BY id
    LIMIT 1;
    IF v_demand_id IS NULL THEN
        INSERT INTO demandes_achat (motif, statut, id_departement, utilisateur_id)
        VALUES ('TEST FOURNISSEURS - COMPARAISON', 'EN_EVALUATION', 1, 3)
        RETURNING id INTO v_demand_id;
    ELSE
        UPDATE demandes_achat
        SET statut = 'EN_EVALUATION'
        WHERE id = v_demand_id;
    END IF;

    INSERT INTO details_demande_achat (id_demande_achat, id_produit, quantite)
    VALUES (v_demand_id, 1, 2)
    ON CONFLICT (id_demande_achat, id_produit) DO UPDATE SET quantite = EXCLUDED.quantite
    RETURNING id INTO v_line_one_id;

    INSERT INTO details_demande_achat (id_demande_achat, id_produit, quantite)
    VALUES (v_demand_id, 2, 5)
    ON CONFLICT (id_demande_achat, id_produit) DO UPDATE SET quantite = EXCLUDED.quantite
    RETURNING id INTO v_line_two_id;

    SELECT id INTO v_price_criterion_id FROM criteres WHERE libelle = 'Prix';
    SELECT id INTO v_delay_criterion_id FROM criteres WHERE libelle = 'Délai de livraison';
    IF v_price_criterion_id IS NULL OR v_delay_criterion_id IS NULL THEN
        RAISE EXCEPTION 'Les criteres Prix et Delai de livraison doivent etre ajoutes par data.sql.';
    END IF;

    INSERT INTO demande_achat_criteres (id_detail_demande_achat, id_critere, valeur)
    VALUES
        (v_line_one_id, v_price_criterion_id, 'Budget test'),
        (v_line_one_id, v_delay_criterion_id, '10 jours'),
        (v_line_two_id, v_price_criterion_id, 'Budget test'),
        (v_line_two_id, v_delay_criterion_id, '7 jours')
    ON CONFLICT (id_detail_demande_achat, id_critere) DO UPDATE SET valeur = EXCLUDED.valeur;

    INSERT INTO fournisseur_demandes (reference, id_demande_achat, id_fournisseur, statut)
    VALUES ('TEST-FOURN-LOCAL', v_demand_id, v_supplier_local_id, 'REPONDU')
    ON CONFLICT (id_demande_achat, id_fournisseur) DO UPDATE SET statut = EXCLUDED.statut
    RETURNING id INTO v_fd_local_id;
    INSERT INTO fournisseur_demandes (reference, id_demande_achat, id_fournisseur, statut)
    VALUES ('TEST-FOURN-RISQUE', v_demand_id, v_supplier_risk_id, 'REPONDU')
    ON CONFLICT (id_demande_achat, id_fournisseur) DO UPDATE SET statut = EXCLUDED.statut
    RETURNING id INTO v_fd_risk_id;
    INSERT INTO fournisseur_demandes (reference, id_demande_achat, id_fournisseur, statut)
    VALUES ('TEST-FOURN-SANS-REPONSE', v_demand_id, v_supplier_silent_id, 'ENVOYEE')
    ON CONFLICT (id_demande_achat, id_fournisseur) DO UPDATE SET statut = EXCLUDED.statut
    RETURNING id INTO v_fd_silent_id;
    INSERT INTO fournisseur_demandes (reference, id_demande_achat, id_fournisseur, statut)
    VALUES ('TEST-FOURN-BLOQUE', v_demand_id, v_supplier_blocked_id, 'ENVOYEE')
    ON CONFLICT (id_demande_achat, id_fournisseur) DO UPDATE SET statut = EXCLUDED.statut
    RETURNING id INTO v_fd_blocked_id;
    INSERT INTO fournisseur_demandes (reference, id_demande_achat, id_fournisseur, statut)
    VALUES ('TEST-FOURN-PARTIEL', v_demand_id, v_supplier_partial_id, 'REPONDU')
    ON CONFLICT (id_demande_achat, id_fournisseur) DO UPDATE SET statut = EXCLUDED.statut
    RETURNING id INTO v_fd_partial_id;

    INSERT INTO details_fournisseur_demande
        (id_fournisseur_demande, id_detail_demande_achat, statut)
    SELECT fd_id, line_id, 'REPONDU'
    FROM (VALUES
        (v_fd_local_id, v_line_one_id), (v_fd_local_id, v_line_two_id),
        (v_fd_risk_id, v_line_one_id), (v_fd_risk_id, v_line_two_id),
        (v_fd_partial_id, v_line_one_id), (v_fd_partial_id, v_line_two_id)
    ) AS sent_lines(fd_id, line_id)
    ON CONFLICT (id_fournisseur_demande, id_detail_demande_achat)
    DO UPDATE SET statut = EXCLUDED.statut;

    INSERT INTO fournisseur_reponses (id_fournisseur_demande, statut)
    VALUES (v_fd_local_id, 'RECUE')
    ON CONFLICT (id_fournisseur_demande) DO UPDATE SET statut = EXCLUDED.statut
    RETURNING id INTO v_response_local_id;
    INSERT INTO fournisseur_reponses (id_fournisseur_demande, statut)
    VALUES (v_fd_risk_id, 'RECUE')
    ON CONFLICT (id_fournisseur_demande) DO UPDATE SET statut = EXCLUDED.statut
    RETURNING id INTO v_response_risk_id;
    INSERT INTO fournisseur_reponses (id_fournisseur_demande, statut)
    VALUES (v_fd_partial_id, 'RECUE')
    ON CONFLICT (id_fournisseur_demande) DO UPDATE SET statut = EXCLUDED.statut
    RETURNING id INTO v_response_partial_id;

    FOR v_offer IN
        SELECT * FROM (VALUES
            (v_fd_local_id, v_response_local_id, '1200000', '250000', '5 jours', '3 jours'),
            (v_fd_risk_id, v_response_risk_id, '1450000', '300000', '8 jours', '5 jours'),
            (v_fd_partial_id, v_response_partial_id, '1300000', '260000', '6 jours', '4 jours')
        ) AS offers(fd_id, response_id, price_one, price_two, delay_one, delay_two)
    LOOP
        FOR v_line IN
            SELECT id, id_produit
            FROM details_demande_achat
            WHERE id_demande_achat = v_demand_id
            ORDER BY id
        LOOP
            IF v_offer.fd_id = v_fd_partial_id AND v_line.id = v_line_two_id THEN
                CONTINUE;
            END IF;

            INSERT INTO details_fournisseur_reponse
                (id_fournisseur_reponse, id_detail_demande_achat, statut)
            VALUES (v_offer.response_id, v_line.id, 'PROPOSE')
            ON CONFLICT (id_fournisseur_reponse, id_detail_demande_achat)
            DO UPDATE SET statut = EXCLUDED.statut
            RETURNING id INTO v_reply_line_id;

            IF v_line.id = v_line_one_id THEN
                v_price_value := v_offer.price_one;
                v_delay_value := v_offer.delay_one;
            ELSE
                v_price_value := v_offer.price_two;
                v_delay_value := v_offer.delay_two;
            END IF;

            INSERT INTO fournisseur_reponse_criteres
                (id_detail_fournisseur_reponse, id_critere, valeur)
            VALUES (v_reply_line_id, v_price_criterion_id, v_price_value)
            ON CONFLICT (id_detail_fournisseur_reponse, id_critere)
            DO UPDATE SET valeur = EXCLUDED.valeur;
            INSERT INTO fournisseur_reponse_criteres
                (id_detail_fournisseur_reponse, id_critere, valeur)
            VALUES (v_reply_line_id, v_delay_criterion_id, v_delay_value)
            ON CONFLICT (id_detail_fournisseur_reponse, id_critere)
            DO UPDATE SET valeur = EXCLUDED.valeur;
        END LOOP;
    END LOOP;
END $$;

COMMIT;
