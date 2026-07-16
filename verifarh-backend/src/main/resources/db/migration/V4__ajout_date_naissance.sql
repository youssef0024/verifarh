-- =============================================================================
-- V4__ajout_date_naissance.sql - Ajoute la date de naissance declaree par le
-- candidat, necessaire au microservice OCR/NLP pour son controle d'identite
-- (comparaison avec la date extraite du CIN scanne - voir identity_evaluator.py
-- du microservice Python). Champ absent jusqu'ici : /process/upload echouait
-- systematiquement en 422 (champ requis manquant).
-- =============================================================================

ALTER TABLE users ADD COLUMN date_naissance DATE NOT NULL DEFAULT '2000-01-01';
ALTER TABLE users ALTER COLUMN date_naissance DROP DEFAULT;

-- Backfill des comptes de demonstration (V2/V3). La valeur de Yasmine
-- correspond exactement au dossier de test DOS-1 du microservice Python
-- (test_documents/), pour que le controle d'identite OCR reussisse en demo.
UPDATE users SET date_naissance = '1996-04-12' WHERE cin = 'BK449213';
UPDATE users SET date_naissance = '1985-06-15' WHERE cin = 'AGENT001';
UPDATE users SET date_naissance = '1980-03-22' WHERE cin = 'ADMIN001';
