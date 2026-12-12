# RepoGuard ML Service (`feature/engine-ml`)

Recommends a GitHub Actions CI/CD pipeline template from a repository's file structure and finding summary.

## Endpoints
- `GET /health`
- `POST /recommend`

## Model & Evaluation
- Classifier: scikit-learn (DecisionTreeClassifier or RandomForestClassifier)
- Held-out accuracy: `0.67` (on 25% test split of the 24-row starter dataset in `data/repos.csv`)
