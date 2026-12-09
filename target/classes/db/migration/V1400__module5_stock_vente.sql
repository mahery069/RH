-- Module 5 : articles, stock, inventaire et ventes

INSERT INTO parametre_systeme(code, valeur, type_valeur, description, created_at, updated_at) VALUES
    ('STOCK_NEGATIF_AUTORISE', 'false', 'TEXT', 'Autorise ou refuse les sorties dépassant le stock disponible', now(), now()),
    ('SEUIL_APPROBATION_AJUSTEMENT', '200000', 'DECIMAL', 'Seuil de valeur des ajustements et rebuts soumis à approbation', now(), now()),
    ('DA_AUTO_ACTIVE', 'true', 'TEXT', 'Active la création automatique des demandes d''achat de réapprovisionnement', now(), now()),
    ('JOURS_CONSOMMATION_MOYENNE', '30', 'INTEGER', 'Fenêtre de calcul de la consommation moyenne du stock', now(), now())
ON CONFLICT (code) DO NOTHING;

CREATE SEQUENCE seq_devis START 1;
CREATE SEQUENCE seq_commande_client START 1;
CREATE SEQUENCE seq_livraison_client START 1;

CREATE TABLE article (
    id              BIGSERIAL PRIMARY KEY,
    code            VARCHAR(50)  NOT NULL UNIQUE,
    code_barre      VARCHAR(100) UNIQUE,
    libelle         VARCHAR(200) NOT NULL,
    categorie       VARCHAR(100),
    type            VARCHAR(30)  NOT NULL,
    unite           VARCHAR(30)  NOT NULL,
    stock_min       NUMERIC(14,3),
    stock_max       NUMERIC(14,3),
    prix_vente      NUMERIC(14,2),
    taux_tva        NUMERIC(5,2) NOT NULL DEFAULT 0,
    actif           BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at      TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT ck_article_type CHECK (type IN ('MATIERE_PREMIERE', 'FOURNITURE', 'PRODUIT_FINI')),
    CONSTRAINT ck_article_stocks CHECK (
        (stock_min IS NULL OR stock_min >= 0)
        AND (stock_max IS NULL OR stock_max >= 0)
        AND (stock_min IS NULL OR stock_max IS NULL OR stock_min <= stock_max)
    ),
    CONSTRAINT ck_article_prix_vente CHECK (prix_vente IS NULL OR prix_vente >= 0),
    CONSTRAINT ck_article_taux_tva CHECK (taux_tva BETWEEN 0 AND 100)
);

CREATE TABLE depot (
    id              BIGSERIAL PRIMARY KEY,
    code            VARCHAR(50)  NOT NULL UNIQUE,
    libelle         VARCHAR(150) NOT NULL,
    type            VARCHAR(20)  NOT NULL,
    actif           BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at      TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT ck_depot_type CHECK (type IN ('MAGASIN', 'PRODUCTION', 'QUARANTAINE'))
);

CREATE TABLE emplacement (
    id              BIGSERIAL PRIMARY KEY,
    id_depot        BIGINT       NOT NULL REFERENCES depot(id),
    code            VARCHAR(50)  NOT NULL,
    libelle         VARCHAR(150),
    actif           BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at      TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT uk_emplacement_depot_code UNIQUE (id_depot, code),
    CONSTRAINT uk_emplacement_id_depot UNIQUE (id, id_depot)
);

CREATE TABLE mouvement_stock (
    id              BIGSERIAL PRIMARY KEY,
    date_mouvement  TIMESTAMP    NOT NULL DEFAULT now(),
    id_article      BIGINT       NOT NULL REFERENCES article(id),
    id_depot        BIGINT       NOT NULL REFERENCES depot(id),
    id_emplacement  BIGINT,
    sens            VARCHAR(10)  NOT NULL,
    type            VARCHAR(30)  NOT NULL,
    quantite        NUMERIC(14,3) NOT NULL,
    cout_unitaire   NUMERIC(14,2),
    document_type   VARCHAR(50)  NOT NULL,
    document_id     BIGINT       NOT NULL,
    ligne_id        BIGINT,
    lot             VARCHAR(100),
    id_utilisateur  BIGINT       NOT NULL REFERENCES utilisateur(id),
    CONSTRAINT fk_mouvement_emplacement_depot
        FOREIGN KEY (id_emplacement, id_depot) REFERENCES emplacement(id, id_depot),
    CONSTRAINT ck_mouvement_sens CHECK (sens IN ('ENTREE', 'SORTIE')),
    CONSTRAINT ck_mouvement_type CHECK (type IN (
        'RECEPTION', 'SORTIE_SERVICE', 'TRANSFERT', 'RETOUR_FOURNISSEUR',
        'RETOUR_CLIENT', 'REBUT', 'AJUSTEMENT', 'QUARANTAINE',
        'LIBERATION_QUARANTAINE', 'LIVRAISON_CLIENT'
    )),
    CONSTRAINT ck_mouvement_quantite CHECK (quantite > 0),
    CONSTRAINT ck_mouvement_cout CHECK (cout_unitaire IS NULL OR cout_unitaire >= 0)
);

CREATE INDEX idx_mouvement_stock_article_depot ON mouvement_stock(id_article, id_depot);
CREATE INDEX idx_mouvement_stock_document ON mouvement_stock(document_type, document_id);
CREATE INDEX idx_mouvement_stock_date ON mouvement_stock(date_mouvement);
CREATE UNIQUE INDEX uk_mouvement_reception_ligne
    ON mouvement_stock(ligne_id) WHERE type = 'RECEPTION' AND ligne_id IS NOT NULL;

CREATE FUNCTION interdire_modification_mouvement_stock() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'Les mouvements de stock sont immuables; utilisez un mouvement inverse';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_mouvement_stock_immuable
    BEFORE UPDATE OR DELETE ON mouvement_stock
    FOR EACH ROW EXECUTE FUNCTION interdire_modification_mouvement_stock();

CREATE TABLE operation_stock (
    id              BIGSERIAL PRIMARY KEY,
    reference       VARCHAR(50)  NOT NULL UNIQUE,
    type            VARCHAR(30)  NOT NULL,
    motif           TEXT         NOT NULL,
    id_utilisateur  BIGINT       NOT NULL REFERENCES utilisateur(id),
    id_article      BIGINT       NOT NULL REFERENCES article(id),
    id_depot        BIGINT       NOT NULL REFERENCES depot(id),
    sens            VARCHAR(10)  NOT NULL,
    quantite        NUMERIC(14,3) NOT NULL,
    cout_unitaire   NUMERIC(14,2),
    lot             VARCHAR(100),
    date_peremption DATE,
    statut          VARCHAR(25)  NOT NULL DEFAULT 'EN_COURS',
    id_approbateur  BIGINT       REFERENCES utilisateur(id),
    date_decision   TIMESTAMP,
    motif_decision  TEXT,
    created_at      TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT ck_operation_stock_type CHECK (
        type IN ('SORTIE_SERVICE', 'RETOUR_FOURNISSEUR', 'RETOUR_CLIENT', 'REBUT', 'AJUSTEMENT')
    ),
    CONSTRAINT ck_operation_stock_sens CHECK (sens IN ('ENTREE', 'SORTIE')),
    CONSTRAINT ck_operation_stock_quantite CHECK (quantite > 0),
    CONSTRAINT ck_operation_stock_cout CHECK (cout_unitaire IS NULL OR cout_unitaire >= 0),
    CONSTRAINT ck_operation_stock_statut CHECK (
        statut IN ('EN_COURS', 'EN_ATTENTE_APPROBATION', 'APPROUVEE', 'EXECUTEE', 'REJETEE')
    ),
    CONSTRAINT ck_operation_stock_decision CHECK (
        statut NOT IN ('APPROUVEE', 'REJETEE')
        OR (id_approbateur IS NOT NULL AND date_decision IS NOT NULL)
    ),
    CONSTRAINT ck_operation_stock_approbateur CHECK (
        id_approbateur IS NULL OR id_approbateur <> id_utilisateur
    )
);

CREATE TABLE stock_valorisation (
    id              BIGSERIAL PRIMARY KEY,
    id_article      BIGINT       NOT NULL UNIQUE REFERENCES article(id),
    cump            NUMERIC(14,2) NOT NULL DEFAULT 0,
    date_maj        TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT ck_stock_valorisation_cump CHECK (cump >= 0)
);

CREATE TABLE stock_lot (
    id                  BIGSERIAL PRIMARY KEY,
    id_article          BIGINT        NOT NULL REFERENCES article(id),
    id_depot            BIGINT        NOT NULL REFERENCES depot(id),
    numero              VARCHAR(100)  NOT NULL,
    date_peremption     DATE,
    created_at          TIMESTAMP     NOT NULL DEFAULT now(),
    updated_at          TIMESTAMP     NOT NULL DEFAULT now(),
    CONSTRAINT uk_stock_lot_article_depot_numero UNIQUE (id_article, id_depot, numero)
);

CREATE INDEX idx_stock_lot_fefo ON stock_lot(id_article, id_depot, date_peremption);

CREATE TABLE stock_reapprovisionnement (
    id                  BIGSERIAL PRIMARY KEY,
    id_article          BIGINT        NOT NULL REFERENCES article(id),
    date_alerte         DATE          NOT NULL,
    consommation_jour   NUMERIC(14,3) NOT NULL,
    jours_restants      NUMERIC(10,2),
    quantite_demandee   NUMERIC(14,3) NOT NULL,
    id_demande_achat    BIGINT        NOT NULL,
    created_at          TIMESTAMP     NOT NULL DEFAULT now(),
    CONSTRAINT uk_stock_reapprovisionnement_article_date UNIQUE (id_article, date_alerte),
    CONSTRAINT ck_stock_reapprovisionnement_quantite CHECK (quantite_demandee > 0),
    CONSTRAINT ck_stock_reapprovisionnement_da CHECK (id_demande_achat > 0)
);

CREATE TABLE transfert_stock (
    id                  BIGSERIAL PRIMARY KEY,
    id_article          BIGINT        NOT NULL REFERENCES article(id),
    id_depot_source     BIGINT        NOT NULL REFERENCES depot(id),
    id_depot_cible      BIGINT        NOT NULL REFERENCES depot(id),
    quantite            NUMERIC(14,3) NOT NULL,
    lot                 VARCHAR(100),
    motif               TEXT          NOT NULL,
    id_utilisateur      BIGINT        NOT NULL REFERENCES utilisateur(id),
    id_mouvement_sortie BIGINT        NOT NULL UNIQUE REFERENCES mouvement_stock(id),
    id_mouvement_entree BIGINT        NOT NULL UNIQUE REFERENCES mouvement_stock(id),
    created_at          TIMESTAMP     NOT NULL DEFAULT now(),
    CONSTRAINT ck_transfert_quantite CHECK (quantite > 0),
    CONSTRAINT ck_transfert_depots CHECK (id_depot_source <> id_depot_cible)
);

CREATE TABLE quarantaine (
    id                  BIGSERIAL PRIMARY KEY,
    id_article          BIGINT        NOT NULL REFERENCES article(id),
    id_depot            BIGINT        NOT NULL REFERENCES depot(id),
    quantite            NUMERIC(14,3) NOT NULL,
    lot                 VARCHAR(100),
    motif               TEXT          NOT NULL,
    origine             VARCHAR(100)  NOT NULL,
    statut              VARCHAR(20)   NOT NULL DEFAULT 'EN_QUARANTAINE',
    id_demandeur        BIGINT        NOT NULL REFERENCES utilisateur(id),
    id_decideur         BIGINT        REFERENCES utilisateur(id),
    motif_decision      TEXT,
    created_at          TIMESTAMP     NOT NULL DEFAULT now(),
    updated_at          TIMESTAMP     NOT NULL DEFAULT now(),
    CONSTRAINT ck_quarantaine_quantite CHECK (quantite > 0),
    CONSTRAINT ck_quarantaine_statut CHECK (statut IN ('EN_QUARANTAINE', 'LIBEREE', 'REBUTEE')),
    CONSTRAINT ck_quarantaine_decision CHECK (
        (statut = 'EN_QUARANTAINE')
        OR (id_decideur IS NOT NULL AND motif_decision IS NOT NULL AND length(trim(motif_decision)) > 0)
    )
);

CREATE INDEX idx_quarantaine_article_depot_statut
    ON quarantaine(id_article, id_depot, statut);

CREATE TABLE inventaire (
    id              BIGSERIAL PRIMARY KEY,
    numero          VARCHAR(50)  NOT NULL UNIQUE,
    date_inventaire TIMESTAMP    NOT NULL DEFAULT now(),
    id_depot        BIGINT       NOT NULL REFERENCES depot(id),
    type            VARCHAR(20)  NOT NULL,
    statut          VARCHAR(20)  NOT NULL DEFAULT 'OUVERT',
    id_ouvert_par   BIGINT       NOT NULL REFERENCES utilisateur(id),
    id_approbateur  BIGINT       REFERENCES utilisateur(id),
    date_approbation TIMESTAMP,
    created_at      TIMESTAMP   NOT NULL DEFAULT now(),
    updated_at      TIMESTAMP   NOT NULL DEFAULT now(),
    CONSTRAINT ck_inventaire_type CHECK (type IN ('TOTAL', 'TOURNANT')),
    CONSTRAINT ck_inventaire_statut CHECK (
        statut IN ('OUVERT', 'COMPTE', 'RAPPROCHE', 'APPROUVE', 'CLOTURE')
    ),
    CONSTRAINT ck_inventaire_approbateur CHECK (
        statut NOT IN ('APPROUVE', 'CLOTURE')
        OR (id_approbateur IS NOT NULL AND id_approbateur <> id_ouvert_par)
    )
);

CREATE INDEX idx_inventaire_depot_statut ON inventaire(id_depot, statut);

CREATE TABLE inventaire_ligne (
    id              BIGSERIAL PRIMARY KEY,
    id_inventaire   BIGINT        NOT NULL REFERENCES inventaire(id),
    id_article      BIGINT        NOT NULL REFERENCES article(id),
    id_emplacement  BIGINT,
    qte_theorique   NUMERIC(14,3) NOT NULL,
    qte_comptee     NUMERIC(14,3),
    ecart           NUMERIC(14,3),
    valeur_ecart    NUMERIC(14,2),
    motif           TEXT,
    created_at      TIMESTAMP     NOT NULL DEFAULT now(),
    updated_at      TIMESTAMP     NOT NULL DEFAULT now(),
    CONSTRAINT fk_inventaire_ligne_emplacement_depot
        FOREIGN KEY (id_emplacement) REFERENCES emplacement(id),
    CONSTRAINT ck_inventaire_ligne_qte_theorique CHECK (qte_theorique >= 0),
    CONSTRAINT ck_inventaire_ligne_qte_comptee CHECK (qte_comptee IS NULL OR qte_comptee >= 0)
);

CREATE UNIQUE INDEX uk_inventaire_ligne_sans_emplacement
    ON inventaire_ligne(id_inventaire, id_article) WHERE id_emplacement IS NULL;
CREATE UNIQUE INDEX uk_inventaire_ligne_avec_emplacement
    ON inventaire_ligne(id_inventaire, id_article, id_emplacement) WHERE id_emplacement IS NOT NULL;
CREATE INDEX idx_inventaire_ligne_article ON inventaire_ligne(id_article);

CREATE TABLE client (
    id              BIGSERIAL PRIMARY KEY,
    code            VARCHAR(50)  NOT NULL UNIQUE,
    nom             VARCHAR(200) NOT NULL,
    email           VARCHAR(254),
    telephone       VARCHAR(30),
    adresse         TEXT,
    actif           BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at      TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE TABLE devis (
    id              BIGSERIAL PRIMARY KEY,
    numero          VARCHAR(50)  NOT NULL UNIQUE,
    id_client       BIGINT       NOT NULL REFERENCES client(id),
    date_devis      DATE         NOT NULL DEFAULT CURRENT_DATE,
    date_validite   DATE,
    statut          VARCHAR(20)  NOT NULL DEFAULT 'BROUILLON',
    created_at      TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at      TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT ck_devis_statut CHECK (
        statut IN ('BROUILLON', 'ENVOYE', 'ACCEPTE', 'REFUSE', 'EXPIRE', 'ANNULE')
    ),
    CONSTRAINT ck_devis_validite CHECK (date_validite IS NULL OR date_validite >= date_devis)
);

CREATE INDEX idx_devis_client_date ON devis(id_client, date_devis);

CREATE TABLE devis_ligne (
    id              BIGSERIAL PRIMARY KEY,
    id_devis        BIGINT        NOT NULL REFERENCES devis(id),
    id_article      BIGINT        REFERENCES article(id),
    description     VARCHAR(255)  NOT NULL,
    quantite        NUMERIC(14,3) NOT NULL,
    prix_unitaire   NUMERIC(14,2) NOT NULL,
    taux_tva        NUMERIC(5,2)  NOT NULL DEFAULT 0,
    created_at      TIMESTAMP     NOT NULL DEFAULT now(),
    updated_at      TIMESTAMP     NOT NULL DEFAULT now(),
    CONSTRAINT ck_devis_ligne_quantite CHECK (quantite > 0),
    CONSTRAINT ck_devis_ligne_prix CHECK (prix_unitaire >= 0),
    CONSTRAINT ck_devis_ligne_tva CHECK (taux_tva BETWEEN 0 AND 100)
);

CREATE INDEX idx_devis_ligne_devis ON devis_ligne(id_devis);

CREATE TABLE commande_client (
    id              BIGSERIAL PRIMARY KEY,
    numero          VARCHAR(50)  NOT NULL UNIQUE,
    id_client       BIGINT       NOT NULL REFERENCES client(id),
    id_devis        BIGINT       REFERENCES devis(id),
    date_commande   DATE         NOT NULL DEFAULT CURRENT_DATE,
    statut          VARCHAR(25)  NOT NULL DEFAULT 'BROUILLON',
    created_at      TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at      TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT ck_commande_client_statut CHECK (
        statut IN ('BROUILLON', 'CONFIRMEE', 'PARTIELLEMENT_LIVREE', 'LIVREE', 'ANNULEE')
    )
);

CREATE INDEX idx_commande_client_client_date ON commande_client(id_client, date_commande);

CREATE TABLE commande_client_ligne (
    id                  BIGSERIAL PRIMARY KEY,
    id_commande         BIGINT        NOT NULL REFERENCES commande_client(id),
    id_article          BIGINT        NOT NULL REFERENCES article(id),
    description         VARCHAR(255)  NOT NULL,
    quantite            NUMERIC(14,3) NOT NULL,
    prix_unitaire       NUMERIC(14,2) NOT NULL,
    taux_tva            NUMERIC(5,2)  NOT NULL DEFAULT 0,
    created_at          TIMESTAMP     NOT NULL DEFAULT now(),
    updated_at          TIMESTAMP     NOT NULL DEFAULT now(),
    CONSTRAINT ck_commande_client_ligne_quantite CHECK (quantite > 0),
    CONSTRAINT ck_commande_client_ligne_prix CHECK (prix_unitaire >= 0),
    CONSTRAINT ck_commande_client_ligne_tva CHECK (taux_tva BETWEEN 0 AND 100)
);

CREATE INDEX idx_commande_client_ligne_commande ON commande_client_ligne(id_commande);

CREATE TABLE reservation_stock (
    id                  BIGSERIAL PRIMARY KEY,
    id_commande_ligne   BIGINT        NOT NULL REFERENCES commande_client_ligne(id),
    id_article          BIGINT        NOT NULL REFERENCES article(id),
    id_depot            BIGINT        NOT NULL REFERENCES depot(id),
    quantite            NUMERIC(14,3) NOT NULL,
    statut              VARCHAR(25)   NOT NULL DEFAULT 'RESERVEE',
    created_at          TIMESTAMP     NOT NULL DEFAULT now(),
    updated_at          TIMESTAMP     NOT NULL DEFAULT now(),
    CONSTRAINT ck_reservation_stock_quantite CHECK (quantite > 0),
    CONSTRAINT ck_reservation_stock_statut CHECK (
        statut IN ('RESERVEE', 'LIVREE_PARTIELLEMENT', 'LIBEREE', 'CONSOMMEE', 'ANNULEE')
    )
);

CREATE INDEX idx_reservation_stock_article_depot_statut
    ON reservation_stock(id_article, id_depot, statut);
CREATE INDEX idx_reservation_stock_commande_ligne ON reservation_stock(id_commande_ligne);

CREATE TABLE livraison_client (
    id                  BIGSERIAL PRIMARY KEY,
    numero              VARCHAR(50)  NOT NULL UNIQUE,
    id_commande         BIGINT       NOT NULL REFERENCES commande_client(id),
    date_livraison      TIMESTAMP    NOT NULL DEFAULT now(),
    statut              VARCHAR(20)  NOT NULL DEFAULT 'BROUILLON',
    created_at          TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at          TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT ck_livraison_client_statut CHECK (
        statut IN ('BROUILLON', 'VALIDEE', 'ANNULEE')
    )
);

CREATE INDEX idx_livraison_client_commande_date ON livraison_client(id_commande, date_livraison);

CREATE TABLE livraison_client_ligne (
    id                      BIGSERIAL PRIMARY KEY,
    id_livraison            BIGINT        NOT NULL REFERENCES livraison_client(id),
    id_commande_ligne       BIGINT        NOT NULL REFERENCES commande_client_ligne(id),
    id_article              BIGINT        NOT NULL REFERENCES article(id),
    quantite                NUMERIC(14,3) NOT NULL,
    id_mouvement_stock      BIGINT        UNIQUE REFERENCES mouvement_stock(id),
    created_at              TIMESTAMP     NOT NULL DEFAULT now(),
    updated_at              TIMESTAMP     NOT NULL DEFAULT now(),
    CONSTRAINT ck_livraison_client_ligne_quantite CHECK (quantite > 0)
);

CREATE INDEX idx_livraison_client_ligne_livraison ON livraison_client_ligne(id_livraison);
CREATE INDEX idx_livraison_client_ligne_commande ON livraison_client_ligne(id_commande_ligne);

CREATE VIEW vue_stock_disponible AS
WITH stock_physique AS (
    SELECT id_article, id_depot,
           SUM(CASE WHEN sens = 'ENTREE' THEN quantite ELSE -quantite END) AS quantite
    FROM mouvement_stock
    GROUP BY id_article, id_depot
),
stock_quarantaine AS (
    SELECT id_article, id_depot, SUM(quantite) AS quantite
    FROM quarantaine
    WHERE statut = 'EN_QUARANTAINE'
    GROUP BY id_article, id_depot
),
stock_reserve AS (
    SELECT id_article, id_depot, SUM(quantite) AS quantite
    FROM reservation_stock
    WHERE statut IN ('RESERVEE', 'LIVREE_PARTIELLEMENT')
    GROUP BY id_article, id_depot
)
SELECT a.id AS id_article,
       d.id AS id_depot,
       COALESCE(sp.quantite, 0) AS quantite_physique,
       COALESCE(sr.quantite, 0) AS quantite_reservee,
       COALESCE(sq.quantite, 0) AS quantite_quarantaine,
       CASE
           WHEN d.type = 'QUARANTAINE' THEN 0
           ELSE COALESCE(sp.quantite, 0)
                - COALESCE(sr.quantite, 0)
                - COALESCE(sq.quantite, 0)
       END AS quantite_disponible
FROM article a
CROSS JOIN depot d
LEFT JOIN stock_physique sp ON sp.id_article = a.id AND sp.id_depot = d.id
LEFT JOIN stock_quarantaine sq ON sq.id_article = a.id AND sq.id_depot = d.id
LEFT JOIN stock_reserve sr ON sr.id_article = a.id AND sr.id_depot = d.id;
