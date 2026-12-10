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
