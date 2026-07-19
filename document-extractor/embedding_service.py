"""
Embedding service using sentence-transformers.

Uses the lightweight *all-MiniLM-L6-v2* model (384-dimensional embeddings)
which is fast to download (~80 MB) and run on CPU.  For higher accuracy,
swap to *all-mpnet-base-v2* (~420 MB, 768-dims).

The model is loaded lazily on first call and cached in ~/.cache/.
"""

import logging
from typing import List, Optional

logger = logging.getLogger(__name__)

# Default model — good balance of speed & quality
_DEFAULT_MODEL = "all-MiniLM-L6-v2"


# ---------------------------------------------------------------------------
# Lazy-loaded singleton for the model
# ---------------------------------------------------------------------------
_model_instance = None
_model_name: Optional[str] = None


def _get_model(model_name: Optional[str] = None):
    """Load (or retrieve cached) sentence-transformers model."""
    global _model_instance, _model_name
    if _model_instance is None:
        name = model_name or _DEFAULT_MODEL
        logger.info("Loading sentence-transformers model: %s", name)
        from sentence_transformers import SentenceTransformer  # slow import

        _model_instance = SentenceTransformer(name)
        _model_name = name
        logger.info("Model loaded (max_seq_length=%d)", _model_instance.max_seq_length)
    return _model_instance


def generate_embedding(
    text: str,
    model_name: Optional[str] = None,
) -> List[float]:
    """
    Generate a dense embedding vector for *text*.

    Parameters
    ----------
    text : str
        The input text to embed.
    model_name : str or None
        HuggingFace model name.  Defaults to *all-MiniLM-L6-v2*.

    Returns
    -------
    List[float]
        Embedding vector as a plain Python list (suitable for JSON
        serialisation).
    """
    model = _get_model(model_name)
    # sentence-transformers expects a list of strings
    embedding = model.encode([text], convert_to_numpy=True)[0]
    return embedding.tolist()


def current_model() -> str:
    """Return the name of the currently loaded model (or the default)."""
    return _model_name or _DEFAULT_MODEL
