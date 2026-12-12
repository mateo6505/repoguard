FEATURE_NAMES = [
    "has_pom",
    "has_gradle",
    "has_package_json",
    "has_requirements",
    "has_dockerfile",
    "has_tests",
    "java_count",
    "js_count",
    "py_count",
]


def extract_features(files: list[str]) -> list[int]:
    """Extract numeric file-structure features from repository file paths."""
    lower = [f.lower() for f in files]
    basenames = {f.rsplit("/", 1)[-1] for f in lower}

    has_pom = int("pom.xml" in basenames)
    has_gradle = int("build.gradle" in basenames or "build.gradle.kts" in basenames)
    has_package_json = int("package.json" in basenames)
    has_requirements = int("requirements.txt" in basenames or "pyproject.toml" in basenames)
    has_dockerfile = int("dockerfile" in basenames)
    has_tests = int(any("test" in f for f in lower))

    java_count = sum(1 for f in lower if f.endswith(".java"))
    js_count = sum(1 for f in lower if f.endswith((".js", ".ts", ".jsx", ".tsx")))
    py_count = sum(1 for f in lower if f.endswith(".py"))

    return [
        has_pom,
        has_gradle,
        has_package_json,
        has_requirements,
        has_dockerfile,
        has_tests,
        java_count,
        js_count,
        py_count,
    ]
