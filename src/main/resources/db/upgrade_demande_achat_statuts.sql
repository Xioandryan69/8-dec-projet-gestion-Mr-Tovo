ALTER TABLE demandes_achat
    DROP CONSTRAINT IF EXISTS demandes_achat_statut_check;

UPDATE demandes_achat
SET statut = CASE
    WHEN statut = 'BROUILLON' THEN 'BROUILLON'
    WHEN statut = 'ANNULEE' THEN 'ANNULEE'
    WHEN statut IN (
        'EN_ATTENTE_GESTIONNAIRE',
        'VALIDEE_GESTIONNAIRE',
        'VALIDEE',
        'ENVOYEE',
        'ENVOYEE_FOURNISSEURS',
        'EN_EVALUATION',
        'LIVREE',
        'CLOTUREE'
    ) THEN 'VALIDEE'
    ELSE statut
END;

ALTER TABLE demandes_achat
    ADD CONSTRAINT demandes_achat_statut_check
        CHECK (statut IN ('BROUILLON', 'VALIDEE', 'ANNULEE'));
