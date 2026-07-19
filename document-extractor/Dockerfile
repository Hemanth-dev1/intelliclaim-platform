# =============================================================================
# IntelliClaim Document Extractor — Python FastAPI microservice
# =============================================================================
# Build:   docker build -t intelliclaim-document-extractor ./document-extractor/
# Run:     docker run --rm -p 8000:8000 \
#             -e KAFKA_BOOTSTRAP_SERVERS=host.docker.internal:9092 \
#             -v /tmp/intelliclaim-documents:/tmp/intelliclaim-documents:ro \
#             intelliclaim-document-extractor
# =============================================================================

FROM python:3.12-slim

# Tesseract OCR + Poppler (for PDF page rendering)
RUN apt-get update && apt-get install -y --no-install-recommends \
    tesseract-ocr \
    tesseract-ocr-eng \
    poppler-utils \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /app

# Copy only requirements first for Docker layer caching
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

# Copy application code
COPY main.py ocr_service.py embedding_service.py kafka_producer.py ./

# Non-root user for security
RUN useradd --create-home --shell /bin/bash extractor
USER extractor

# The Document Service stores files on a shared volume mounted here
EXPOSE 8000

ENV KAFKA_BOOTSTRAP_SERVERS=localhost:9092

CMD ["uvicorn", "main:app", "--host", "0.0.0.0", "--port", "8000"]
