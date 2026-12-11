ALTER TABLE mouvements
    ADD COLUMN IF NOT EXISTS id_departement_destination INT
        REFERENCES departements(id);
