# MyPDF Ultimate — Self-Hosted Document Conversion Backend

While **MyPDF** performs 100% of Image-to-PDF conversion, Non-Destructive Image Editing, Lossless PDF Merging & Reordering, PDF-to-Image rendering, and Target-Size PDF Compression **locally on-device**, complex Office formats (`DOCX`, `PPTX`, `XLSX` ↔ `PDF`) can optionally use this self-hosted FastAPI microservice.

## Quick Start (Local or Docker)

```bash
pip install fastapi uvicorn python-multipart
uvicorn app.main:app --host 0.0.0.0 --port 8000
```

## Endpoints
- `GET /health` — Service health & version status.
- `POST /api/v1/convert/office-to-pdf` — Converts `.docx`, `.pptx`, `.xlsx`, or `.html` to PDF using headless LibreOffice with automatic temp-file cleanup and 50 MB size validation.
