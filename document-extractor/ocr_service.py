"""
OCR service using pytesseract.

Supports common image formats (PNG, JPEG, TIFF, etc.) directly.
For PDF files, uses pdf2image to convert pages to images first.

In production, swap this with a document AI API (e.g., AWS Textract,
Google Document AI, Azure Document Intelligence) for higher accuracy.
"""

import io
import logging
import os
from pathlib import Path
from typing import Optional

from PIL import Image

logger = logging.getLogger(__name__)

# ---------------------------------------------------------------------------
# Supported image MIME types (direct OCR)
# ---------------------------------------------------------------------------
IMAGE_MIME_TYPES = {
    "image/png",
    "image/jpeg",
    "image/jpg",
    "image/tiff",
    "image/tif",
    "image/bmp",
    "image/webp",
}

# ---------------------------------------------------------------------------
# PDF (requires pdf2image + poppler-utils on the system)
# ---------------------------------------------------------------------------
SUPPORTED_PDF_MIME = {"application/pdf"}


def extract_text(file_path: str, content_type: Optional[str] = None) -> str:
    """
    Run OCR on the file at *file_path* and return the extracted text.

    Parameters
    ----------
    file_path : str
        Absolute path to the stored document.
    content_type : str or None
        MIME type hint from the upload metadata.  When provided, it is
        used to decide whether to treat the file as a PDF even if the
        extension is ambiguous.

    Returns
    -------
    str
        Concatenated OCR text.
    """
    path = Path(file_path)
    if not path.is_file():
        raise FileNotFoundError(f"Document not found at: {file_path}")

    # Determine whether this is a PDF
    mime = (content_type or "").lower()
    is_pdf = mime in SUPPORTED_PDF_MIME or path.suffix.lower() == ".pdf"

    try:
        if is_pdf:
            return _ocr_pdf(path)
        else:
            return _ocr_image(path)
    except Exception as exc:
        logger.error("OCR failed for %s: %s", file_path, exc)
        raise RuntimeError(f"OCR processing failed: {exc}") from exc


def _ocr_image(image_path: Path) -> str:
    """Extract text from a single image file via pytesseract."""
    import pytesseract  # lazy import

    with Image.open(image_path) as img:
        text = pytesseract.image_to_string(img)
    logger.debug("OCR extracted %d characters from %s", len(text), image_path.name)
    return text.strip()


def _ocr_pdf(pdf_path: Path) -> str:
    """Convert PDF pages to images and run OCR on each page."""
    try:
        from pdf2image import convert_from_path
    except ImportError:
        raise RuntimeError(
            "pdf2image is required for PDF OCR. "
            "Install it via: pip install pdf2image\n"
            "Also ensure poppler-utils is installed on the system:\n"
            "  apt-get install -y poppler-utils"
        )

    images = convert_from_path(str(pdf_path), dpi=300)
    logger.debug("PDF has %d pages — converting to images", len(images))

    extracted_parts: list[str] = []
    for page_num, img in enumerate(images, start=1):
        import pytesseract

        text = pytesseract.image_to_string(img)
        if text.strip():
            extracted_parts.append(f"--- Page {page_num} ---\n{text.strip()}")

    result = "\n\n".join(extracted_parts)
    logger.debug(
        "OCR extracted %d characters from %d-page PDF %s",
        len(result), len(images), pdf_path.name,
    )
    return result
