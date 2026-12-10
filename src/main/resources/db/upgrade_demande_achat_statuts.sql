ALTER TABLE demandes_achat
    DROP CONSTRAINT IF EXISTS demandes_achat_statut_check;

UPDATE demandes_achat
SET statut = 'VALIDEE'
WHERE statut NOT IN ('BROUILLON', 'ANNULEE');

ALTER TABLE demandes_achat
    ADD CONSTRAINT demandes_achat_statut_check
        CHECK (statut IN ('BROUILLON', 'VALIDEE', 'ANNULEE'));
