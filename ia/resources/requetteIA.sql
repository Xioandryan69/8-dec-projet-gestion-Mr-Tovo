-- =====================================================
-- 1. ROLES
-- =====================================================

CREATE TABLE roles (
    id BIGSERIAL PRIMARY KEY,
    nom VARCHAR(100) NOT NULL UNIQUE
);

-- =====================================================
-- 2. UTILISATEURS
-- =====================================================

CREATE TABLE utilisateurs (
    id BIGSERIAL PRIMARY KEY,
    nom VARCHAR(150) NOT NULL,
    email VARCHAR(150) UNIQUE NOT NULL,
    role_id BIGINT REFERENCES roles(id),
    statut VARCHAR(50),
    date_creation TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- =====================================================
-- 3. CATEGORIES DE PRODUITS
-- =====================================================

CREATE TABLE categories (
    id BIGSERIAL PRIMARY KEY,
    nom VARCHAR(150) NOT NULL UNIQUE,
    description TEXT
);

-- =====================================================
-- 4. PRODUITS
-- =====================================================

CREATE TABLE produits (
    id BIGSERIAL PRIMARY KEY,
    reference VARCHAR(100) UNIQUE NOT NULL,
    nom VARCHAR(200) NOT NULL,
    description TEXT,
    categorie_id BIGINT REFERENCES categories(id),
    prix_achat NUMERIC(12,2) DEFAULT 0,
    prix_vente NUMERIC(12,2) DEFAULT 0,
    seuil_alerte NUMERIC(12,2) DEFAULT 0,
    actif BOOLEAN DEFAULT TRUE,
    date_creation TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- =====================================================
-- 5. ENTREPOTS
-- =====================================================

CREATE TABLE entrepots (
    id BIGSERIAL PRIMARY KEY,
    nom VARCHAR(150) NOT NULL,
    adresse TEXT,
    actif BOOLEAN DEFAULT TRUE
);

-- =====================================================
-- 6. STOCKS
-- Quantité disponible d'un produit dans un entrepôt
-- =====================================================

CREATE TABLE stocks (
    id BIGSERIAL PRIMARY KEY,
    produit_id BIGINT NOT NULL REFERENCES produits(id),
    entrepot_id BIGINT NOT NULL REFERENCES entrepots(id),
    quantite NUMERIC(12,2) NOT NULL DEFAULT 0,
    date_mise_a_jour TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(produit_id, entrepot_id)
);

-- =====================================================
-- 7. FOURNISSEURS
-- =====================================================

CREATE TABLE fournisseurs (
    id BIGSERIAL PRIMARY KEY,
    nom VARCHAR(200) NOT NULL,
    telephone VARCHAR(30),
    email VARCHAR(150),
    adresse TEXT,
    actif BOOLEAN DEFAULT TRUE
);

-- =====================================================
-- 8. ACHATS
-- =====================================================

CREATE TABLE achats (
    id BIGSERIAL PRIMARY KEY,
    fournisseur_id BIGINT REFERENCES fournisseurs(id),
    utilisateur_id BIGINT REFERENCES utilisateurs(id),
    numero_achat VARCHAR(100) UNIQUE NOT NULL,
    montant_total NUMERIC(12,2) DEFAULT 0,
    statut VARCHAR(50) NOT NULL DEFAULT 'EN_ATTENTE',
    date_achat TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- =====================================================
-- 9. DETAILS DES ACHATS
-- =====================================================

CREATE TABLE details_achats (
    id BIGSERIAL PRIMARY KEY,
    achat_id BIGINT NOT NULL REFERENCES achats(id),
    produit_id BIGINT NOT NULL REFERENCES produits(id),
    quantite NUMERIC(12,2) NOT NULL,
    prix_unitaire NUMERIC(12,2) NOT NULL,
    sous_total NUMERIC(12,2) NOT NULL
);

-- =====================================================
-- 10. COMMANDES CLIENTS
-- =====================================================

CREATE TABLE commandes (
    id BIGSERIAL PRIMARY KEY,
    utilisateur_id BIGINT REFERENCES utilisateurs(id),
    numero_commande VARCHAR(100) UNIQUE NOT NULL,
    montant_total NUMERIC(12,2) DEFAULT 0,
    statut VARCHAR(50) NOT NULL DEFAULT 'EN_ATTENTE',
    date_commande TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- =====================================================
-- 11. DETAILS DES COMMANDES
-- =====================================================

CREATE TABLE details_commandes (
    id BIGSERIAL PRIMARY KEY,
    commande_id BIGINT NOT NULL REFERENCES commandes(id),
    produit_id BIGINT NOT NULL REFERENCES produits(id),
    quantite NUMERIC(12,2) NOT NULL,
    prix_unitaire NUMERIC(12,2) NOT NULL,
    sous_total NUMERIC(12,2) NOT NULL
);

-- =====================================================
-- 12. MOUVEMENTS DE STOCK
-- =====================================================

CREATE TABLE mouvements_stock (
    id BIGSERIAL PRIMARY KEY,
    produit_id BIGINT NOT NULL REFERENCES produits(id),
    entrepot_id BIGINT NOT NULL REFERENCES entrepots(id),
    utilisateur_id BIGINT REFERENCES utilisateurs(id),

    type_mouvement VARCHAR(30) NOT NULL,
    quantite NUMERIC(12,2) NOT NULL,

    origine VARCHAR(50),
    origine_id BIGINT,

    motif TEXT,
    date_mouvement TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    CHECK (type_mouvement IN (
        'ENTREE',
        'SORTIE',
        'TRANSFERT_ENTREE',
        'TRANSFERT_SORTIE',
        'AJUSTEMENT'
    ))
);

-- =====================================================
-- 13. TRANSFERTS ENTRE ENTREPOTS
-- =====================================================

CREATE TABLE transferts_stock (
    id BIGSERIAL PRIMARY KEY,
    entrepot_source_id BIGINT NOT NULL REFERENCES entrepots(id),
    entrepot_destination_id BIGINT NOT NULL REFERENCES entrepots(id),
    utilisateur_id BIGINT REFERENCES utilisateurs(id),
    statut VARCHAR(50) DEFAULT 'EN_ATTENTE',
    date_transfert TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- =====================================================
-- 14. DETAILS DES TRANSFERTS
-- =====================================================

CREATE TABLE details_transferts (
    id BIGSERIAL PRIMARY KEY,
    transfert_id BIGINT NOT NULL REFERENCES transferts_stock(id),
    produit_id BIGINT NOT NULL REFERENCES produits(id),
    quantite NUMERIC(12,2) NOT NULL
);