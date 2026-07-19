#!/bin/bash
# =============================================================================
# PostgreSQL Initialization Script
# =============================================================================
#
# This script runs once when the PostgreSQL container is first created.
# It creates the additional databases needed by IntelliClaim services.
# The first database (intelliclaim_auth) is created automatically via the
# POSTGRES_DB environment variable in docker-compose.yml.
#
# =============================================================================

set -e

# --- Create database for the Application Service ---
psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "postgres" <<-EOSQL
    CREATE DATABASE intelliclaim_applications
        WITH OWNER = intelliclaim
        ENCODING = 'UTF8'
        CONNECTION LIMIT = -1;
EOSQL

echo "Created database: intelliclaim_applications"

# --- Create database for the AI Service ---
psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "postgres" <<-EOSQL
    CREATE DATABASE intelliclaim_ai
        WITH OWNER = intelliclaim
        ENCODING = 'UTF8'
        CONNECTION LIMIT = -1;
EOSQL

echo "Created database: intelliclaim_ai"

# Enable pgvector extension in the AI database (required for vector similarity search)
psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "intelliclaim_ai" <<-EOSQL
    CREATE EXTENSION IF NOT EXISTS vector;
EOSQL

echo "Enabled pgvector extension in intelliclaim_ai"

echo "All Postgres databases initialized successfully."
