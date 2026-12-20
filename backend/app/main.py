from fastapi import FastAPI, File, UploadFile, HTTPException
from fastapi.responses import FileResponse
import os
import shutil
import subprocess
import tempfile
import uuid

app = FastAPI(
    title="MyPDF Ultimate Conversion Backend",
    description="Self-hosted document conversion microservice for Office-to-PDF and PDF-to-Office jobs using LibreOffice headless and Ghostscript.",
    version="1.0.0",
)

MAX_UPLOAD_BYTES = 50 * 1024 * 1024  # 50 MB limit


@app.get("/health")
def health_check():
    return {
        "status": "ok",
        "service": "MyPDF Ultimate Backend",
        "author": "Mohan Saini",
    }


@app.post("/api/v1/convert/office-to-pdf")
async def convert_office_to_pdf(file: UploadFile = File(...)):
    allowed_exts = {".doc", ".docx", ".ppt", ".pptx", ".xls", ".xlsx", ".html"}
    _, ext = os.path.splitext(file.filename or "")
    if ext.lower() not in allowed_exts:
        raise HTTPException(
            status_code=400,
            detail=f"Unsupported extension '{ext}'. Allowed: {sorted(allowed_exts)}",
        )

    work_dir = tempfile.mkdtemp(prefix=f"mypdf_job_{uuid.uuid4().hex[:8]}_")
    input_path = os.path.join(work_dir, f"input{ext.lower()}")

    with open(input_path, "wb") as out_f:
        total = 0
        while chunk := await file.read(65536):
            total += len(chunk)
            if total > MAX_UPLOAD_BYTES:
                shutil.rmtree(work_dir, ignore_errors=True)
                raise HTTPException(status_code=413, detail="Uploaded file exceeds 50 MB limit.")
            out_f.write(chunk)

    cmd = [
        "soffice",
        "--headless",
        "--convert-to",
        "pdf",
        "--outdir",
        work_dir,
        input_path,
    ]
    result = subprocess.run(cmd, capture_output=True, text=True, timeout=60)
    output_pdf = os.path.join(work_dir, "input.pdf")

    if result.returncode != 0 or not os.path.exists(output_pdf):
        shutil.rmtree(work_dir, ignore_errors=True)
        raise HTTPException(
            status_code=500,
            detail=f"LibreOffice conversion failed: {result.stderr.strip()}",
        )

    safe_name = os.path.splitext(os.path.basename(file.filename or "document"))[0] + ".pdf"
    return FileResponse(
        path=output_pdf,
        media_type="application/pdf",
        filename=safe_name,
    )
