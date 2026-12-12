from pathlib import Path
import joblib
from fastapi import FastAPI
from pydantic import BaseModel

from app.features import extract_features

ROOT = Path(__file__).resolve().parent.parent
MODEL_PATH = ROOT / "app" / "model.joblib"
TEMPLATES_DIR = ROOT / "templates"

TEMPLATE_NAMES = {
    "java-maven": "Java Maven CI",
    "java-gradle": "Java Gradle CI",
    "node-npm": "Node.js npm CI",
    "python-pip": "Python pip CI",
    "docker-image": "Docker Image CI",
    "security-only": "Security Scan",
}

app = FastAPI(title="RepoGuard ML Service")
_model = joblib.load(MODEL_PATH) if MODEL_PATH.exists() else None


class RecommendRequest(BaseModel):
    files: list[str]
    findingsSummary: dict[str, int] = {}


@app.get("/health")
def health() -> dict[str, str]:
    return {"status": "ok"}


@app.post("/recommend")
def recommend(req: RecommendRequest) -> dict:
    feats = extract_features(req.files)
    if _model is not None:
        probs = _model.predict_proba([feats])[0]
        classes = _model.classes_
        best_idx = int(probs.argmax())
        template_id = str(classes[best_idx])
        confidence = round(float(probs[best_idx]), 2)
    else:
        template_id = "security-only"
        confidence = 0.5

    yaml_path = TEMPLATES_DIR / f"{template_id}.yml"
    yaml_text = yaml_path.read_text() if yaml_path.exists() else ""

    return {
        "recommendations": [
            {
                "templateId": template_id,
                "name": TEMPLATE_NAMES.get(template_id, template_id),
                "confidence": confidence,
                "reason": f"Detected project structure matching {template_id}",
                "yaml": yaml_text,
            }
        ]
    }
