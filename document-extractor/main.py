"""
FastAPI microservice for document OCR extraction and embedding generation.

Endpoints
---------
POST /extract
    Accepts a document reference, runs OCR + embedding, publishes a
    ``document-extracted`` event to Kafka, and returns the result.
GET  /health
    Simple liveness check.
"""

import logging
import os
import sys
from contextlib import asynccontextmanager
from typing import List, Optional

from fastapi import FastAPI, HTTPException
from pydantic import BaseModel

from embedding_service import current_model, generate_embedding
from kafka_producer import close as close_kafka
from kafka_producer import publish_document_extracted
from ocr_service import extract_text

# ---------------------------------------------------------------------------
# Logging
# ---------------------------------------------------------------------------
logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s [%(levelname)s] %(name)s: %(message)s",
    stream=sys.stdout,
)
logger = logging.getLogger(__name__)

# ---------------------------------------------------------------------------
# Lifecycle
# ---------------------------------------------------------------------------


@asynccontextmanager
async def lifespan(app: FastAPI):
    """Startup / shutdown hooks."""
    logger.info("Document Extractor service starting up")
    yield
    logger.info("Shutting down — closing Kafka producer")
    close_kafka()


# ---------------------------------------------------------------------------
# App
# ---------------------------------------------------------------------------

app = FastAPI(
    title="IntelliClaim Document Extractor",
    description="OCR extraction + embedding generation for uploaded documents",
    version="1.0.0",
    lifespan=lifespan,
)

# ---------------------------------------------------------------------------
# Request / Response models
# ---------------------------------------------------------------------------


class ExtractRequest(BaseModel):
    """Payload for the POST /extract endpoint."""

    document_id: str
    """MongoDB ``_id`` of the uploaded document."""

    storage_path: str
    """Absolute filesystem path to the stored document file."""

    content_type: Optional[str] = None
    """MIME type hint (e.g. ``image/png``, ``application/pdf``)."""

    application_id: Optional[int] = None
    """Associated loan/claim application ID, if known."""


class ExtractResponse(BaseModel):
    """Result returned synchronously from the extraction."""

    document_id: str
    extracted_text: str
    embedding: List[float]
    embedding_model: str
    embedding_dimensions: int
    kafka_published: bool


# ---------------------------------------------------------------------------
# Routes
# ---------------------------------------------------------------------------


@app.get("/health")
async def health():
    return {"status": "ok"}


@app.post("/extract", response_model=ExtractResponse)
async def extract(request: ExtractRequest):
    """
    Accept a document reference, perform OCR + embedding, publish a
    ``document-extracted`` event to Kafka, and return the results.

    The caller is expected to have already uploaded the file via the
    Document Service — this service reads the file from the shared
    filesystem path provided in *storage_path*.
    """
    # 1. Validate the file exists
    if not os.path.isfile(request.storage_path):
        raise HTTPException(
            status_code=404,
            detail=f"File not found at path: {request.storage_path}",
        )

    # 2. OCR — extract text
    logger.info(
        "Extracting text for doc %s (content_type=%s)",
        request.document_id,
        request.content_type,
    )
    try:
        extracted_text = extract_text(request.storage_path, request.content_type)
    except RuntimeError as exc:
        raise HTTPException(status_code=500, detail=str(exc))

    if not extracted_text:
        extracted_text = ""  # ensure not-None for serialisation
        logger.warning("No text extracted from doc %s", request.document_id)

    # 3. Generate embeddings
    logger.info("Generating embeddings for doc %s (%d chars)", request.document_id, len(extracted_text))
    embedding = generate_embedding(extracted_text) if extracted_text else []
    model_name = current_model()

    # 4. Publish event to Kafka (best-effort — still return results on failure)
    kafka_ok = True
    try:
        publish_document_extracted(
            document_id=request.document_id,
            extracted_text=extracted_text,
            embedding=embedding,
            embedding_model=model_name,
            application_id=request.application_id,
        )
        logger.info("Document-extracted event published for doc %s", request.document_id)
    except Exception:
        logger.exception("Kafka publish failed for doc %s — returning results anyway", request.document_id)
        kafka_ok = False

    # 5. Return result
    return ExtractResponse(
        document_id=request.document_id,
        extracted_text=extracted_text,
        embedding=embedding,
        embedding_model=model_name,
        embedding_dimensions=len(embedding),
        kafka_published=kafka_ok,
    )
