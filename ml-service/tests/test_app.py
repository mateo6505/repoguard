from fastapi.testclient import TestClient
from app.main import app

client = TestClient(app)


def test_health():
    res = client.get("/health")
    assert res.status_code == 200
    assert res.json() == {"status": "ok"}


def test_recommend_maven():
    res = client.post(
        "/recommend",
        json={
            "files": ["pom.xml", "src/main/java/App.java", "src/test/java/AppTest.java"],
            "findingsSummary": {"CODE": 1},
        },
    )
    assert res.status_code == 200
    data = res.json()
    assert len(data["recommendations"]) == 1
    assert data["recommendations"][0]["templateId"] == "java-maven"
    assert "mvnw" in data["recommendations"][0]["yaml"]
