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
