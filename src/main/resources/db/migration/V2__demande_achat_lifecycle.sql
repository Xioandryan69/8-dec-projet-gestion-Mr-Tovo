ALTER TABLE demandes_achat
    DROP CONSTRAINT demandes_achat_statut_check;

UPDATE demandes_achat
SET statut = CASE statut
    WHEN 'ENVOYEE' THEN 'SOUMISE'
    WHEN 'EN_EVALUATION' THEN 'VALIDEE'
    WHEN 'ANNULEE' THEN 'CLOTUREE'
    ELSE statut
END;

ALTER TABLE demandes_achat
    ADD CONSTRAINT demandes_achat_statut_check
        CHECK (statut IN ('BROUILLON', 'SOUMISE', 'VALIDEE', 'ENVOYEE_FOURNISSEURS', 'CLOTUREE'));
