-- Complements au schema genere par Hibernate (ddl-auto=update, profil tp).
-- Script reproductible : il peut etre execute plusieurs fois sans erreur.
-- A lancer avec le compte tp_api, APRES un premier demarrage de l'application.

-- 1. Email unique sans tenir compte des majuscules/minuscules
CREATE UNIQUE INDEX IF NOT EXISTS ux_users_email_lower
    ON users (LOWER(email));

-- 2. Le prix d'un produit doit etre strictement positif
ALTER TABLE products DROP CONSTRAINT IF EXISTS ck_products_price_positive;
ALTER TABLE products ADD CONSTRAINT ck_products_price_positive CHECK (price > 0);
