-- =============================================================================
-- V5__ajout_champs_extraits.sql - Stocke les champs extraits par OCR
-- (champs_extraits.cin/diplome/cv retournes par le microservice Python),
-- necessaires au chatbot pour construire son contexte (voir
-- chat/context_builder.py::_formater_documents). Absent jusqu'ici : le chat
-- ne pouvait jamais repondre sur le contenu reel des documents.
-- =============================================================================

ALTER TABLE candidatures ADD COLUMN champs_extraits_json JSONB;
