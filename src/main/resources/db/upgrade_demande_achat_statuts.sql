ALTER TABLE demandes_achat
    DROP CONSTRAINT IF EXISTS demandes_achat_statut_check;

UPDATE demandes_achat
SET statut = 'VALIDEE'
WHERE statut NOT IN ('BROUILLON', 'ANNULEE');

ALTER TABLE demandes_achat
    ADD CONSTRAINT demandes_achat_statut_check
        CHECK (statut IN ('BROUILLON', 'VALIDEE', 'ANNULEE'));

ALTER TABLE fournisseur_demandes
    DROP CONSTRAINT IF EXISTS fournisseur_demandes_statut_check;

ALTER TABLE fournisseur_demandes
    ADD CONSTRAINT fournisseur_demandes_statut_check
        CHECK (statut IN ('A_ENVOYER', 'EN_COURS', 'ENVOYEE', 'ECHEC', 'REPONDU', 'ANNULEE'));

CREATE TABLE IF NOT EXISTS fournisseur_comparaisons_ia (
    id BIGSERIAL PRIMARY KEY,
    id_demande_achat INT NOT NULL REFERENCES demandes_achat(id) ON DELETE CASCADE,
    criteres_selectionnes TEXT NOT NULL,
    resultat_json TEXT NOT NULL,
    modele VARCHAR(100) NOT NULL,
    date_analyse TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

ALTER TABLE bons_commande
    DROP CONSTRAINT IF EXISTS bons_commande_statut_check;

UPDATE bons_commande
SET statut = CASE
    WHEN statut = 'EN COURS DE LIVRAISON' THEN 'ENVOYE'
    WHEN statut IN ('BROUILLON', 'VALIDE', 'ENVOYE', 'PARTIELLEMENT_LIVRE', 'LIVRE', 'ANNULE')
        THEN statut
    ELSE 'BROUILLON'
END;

ALTER TABLE bons_commande
    ADD CONSTRAINT bons_commande_statut_check
        CHECK (statut IN (
            'BROUILLON', 'VALIDE', 'ENVOYE', 'PARTIELLEMENT_LIVRE', 'LIVRE', 'ANNULE'
        ));

CREATE UNIQUE INDEX IF NOT EXISTS uq_bons_commande_fournisseur_reponse
    ON bons_commande (id_fournisseur_reponse);

ALTER TABLE bons_reception
    DROP CONSTRAINT IF EXISTS bons_reception_statut_check;

ALTER TABLE bons_reception
    ADD CONSTRAINT bons_reception_statut_check
        CHECK (statut IN (
            'BROUILLON', 'ANNULE', 'VALIDE',
            'CONFORME', 'PARTIELLEMENT_CONFORME', 'NON_CONFORME'
        ));

ALTER TABLE bons_retour
    ADD COLUMN IF NOT EXISTS id_bon_reception BIGINT;

ALTER TABLE bons_retour
    DROP CONSTRAINT IF EXISTS fk_bons_retour_bon_reception;

ALTER TABLE bons_retour
    ADD CONSTRAINT fk_bons_retour_bon_reception
        FOREIGN KEY (id_bon_reception) REFERENCES bons_reception (id);

ALTER TABLE bons_retour
    DROP CONSTRAINT IF EXISTS bons_retour_statut_check;

UPDATE bons_retour
SET statut = CASE
    WHEN statut IN ('CONFORME', 'PARTIELLEMENT_CONFORME', 'NON_CONFORME') THEN 'VALIDE'
    WHEN statut IN ('BROUILLON', 'VALIDE', 'ENVOYE', 'CLOTURE', 'ANNULE') THEN statut
    ELSE 'BROUILLON'
END;

ALTER TABLE bons_retour
    ADD CONSTRAINT bons_retour_statut_check
        CHECK (statut IN ('BROUILLON', 'VALIDE', 'ENVOYE', 'CLOTURE', 'ANNULE'));

CREATE TABLE IF NOT EXISTS factures (
    id BIGSERIAL PRIMARY KEY,
    reference VARCHAR(100) NOT NULL UNIQUE,
    id_bon_commande BIGINT NOT NULL REFERENCES bons_commande (id),
    id_bon_livraison BIGINT NOT NULL REFERENCES bons_livraison (id),
    id_bon_reception BIGINT UNIQUE REFERENCES bons_reception (id),
    id_fournisseur BIGINT NOT NULL REFERENCES fournisseurs (id),
    utilisateur_id BIGINT REFERENCES utilisateurs (id),
    date_facture DATE NOT NULL DEFAULT CURRENT_DATE,
    date_echeance DATE,
    montant_ht NUMERIC(15, 2) NOT NULL DEFAULT 0,
    tva NUMERIC(15, 2) NOT NULL DEFAULT 0,
    montant_ttc NUMERIC(15, 2) NOT NULL DEFAULT 0,
    statut VARCHAR(30) NOT NULL DEFAULT 'BROUILLON' CHECK (
        statut IN ('BROUILLON', 'VALIDEE', 'PAYEE', 'LITIGE')
    ),
    observation TEXT
);

CREATE TABLE IF NOT EXISTS details_facture (
    id BIGSERIAL PRIMARY KEY,
    id_facture BIGINT NOT NULL REFERENCES factures (id) ON DELETE CASCADE,
    id_produit BIGINT NOT NULL REFERENCES produits (id),
    quantite_facturee NUMERIC(15, 2) NOT NULL,
    prix_unitaire NUMERIC(15, 2) NOT NULL,
    montant_ligne NUMERIC(15, 2) GENERATED ALWAYS AS (
        quantite_facturee * prix_unitaire
    ) STORED
);

ALTER TABLE factures
    ADD COLUMN IF NOT EXISTS id_bon_reception BIGINT;

ALTER TABLE factures
    DROP CONSTRAINT IF EXISTS fk_factures_bon_reception;

ALTER TABLE factures
    ADD CONSTRAINT fk_factures_bon_reception
        FOREIGN KEY (id_bon_reception) REFERENCES bons_reception (id);

CREATE UNIQUE INDEX IF NOT EXISTS uq_factures_bon_reception
    ON factures (id_bon_reception);
