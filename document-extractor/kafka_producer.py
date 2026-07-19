"""
Kafka producer for publishing ``document-extracted`` events.

Uses the ``kafka-python`` library.  The producer is configured from
environment variables so the same image works across environments
without rebuilding.

Environment variables
---------------------
KAFKA_BOOTSTRAP_SERVERS
    Comma-separated ``host:port`` list.  Default: ``localhost:9092``
"""

import json
import logging
import os
from datetime import datetime, timezone
from typing import Any, Dict, List, Optional

from kafka import KafkaProducer

logger = logging.getLogger(__name__)

_TOPIC = "document-extracted"

# ---------------------------------------------------------------------------
# Singleton producer
# ---------------------------------------------------------------------------
_producer: Optional[KafkaProducer] = None


def _get_producer() -> KafkaProducer:
    global _producer
    if _producer is None:
        bootstrap = os.environ.get(
            "KAFKA_BOOTSTRAP_SERVERS", "localhost:9092"
        )
        logger.info("Connecting Kafka producer to %s", bootstrap)
        _producer = KafkaProducer(
            bootstrap_servers=bootstrap,
            value_serializer=lambda v: json.dumps(v, default=str).encode("utf-8"),
            key_serializer=lambda k: (k or "").encode("utf-8"),
            acks="all",        # wait for all in-sync replicas
            retries=3,
        )
        logger.info("Kafka producer initialised")
    return _producer


# ---------------------------------------------------------------------------
# Public API
# ---------------------------------------------------------------------------


def publish_document_extracted(
    document_id: str,
    extracted_text: str,
    embedding: List[float],
    embedding_model: str,
    application_id: Optional[int] = None,
) -> None:
    """
    Publish a ``document-extracted`` event to Kafka.

    Parameters
    ----------
    document_id : str
        Unique document identifier (MongoDB ``_id``).
    extracted_text : str
        Full OCR-extracted text content.
    embedding : list[float]
        Dense vector representation of *extracted_text*.
    embedding_model : str
        Name of the model used to produce the embedding (for traceability).
    application_id : int or None
        Associated loan/claim application ID (forwarded from the upload
        event, if available).
    """
    event: Dict[str, Any] = {
        "document_id": document_id,
        "application_id": application_id,
        "extracted_text": extracted_text,
        "embedding": embedding,
        "embedding_model": embedding_model,
        "timestamp": datetime.now(timezone.utc).isoformat(),
    }

    producer = _get_producer()
    future = producer.send(
        _TOPIC,
        key=document_id.encode("utf-8"),
        value=event,
    )
    # Block briefly so callers know immediately if the send failed
    try:
        record_metadata = future.get(timeout=10)
        logger.info(
            "Published document-extracted event for doc %s "
            "to %s [p=%d, o=%d]",
            document_id,
            _TOPIC,
            record_metadata.partition,
            record_metadata.offset,
        )
    except Exception:
        logger.exception(
            "Failed to publish document-extracted event for doc %s", document_id
        )
        raise


def close() -> None:
    """Flush and close the producer (call on shutdown)."""
    global _producer
    if _producer is not None:
        _producer.flush()
        _producer.close()
        _producer = None
        logger.info("Kafka producer closed")
