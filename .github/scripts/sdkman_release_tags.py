import json
import re
import sys
from pathlib import Path


def version_key(version: str) -> tuple[int, int, int, int, int] | None:
    match = re.fullmatch(r"(\d+)\.(\d+)\.(\d+)(?:-(M|RC)(\d+))?", version)
    if match is None:
        return None
    major, minor, patch, kind, number = match.groups()
    return (
        int(major),
        int(minor),
        int(patch),
        {"M": 0, "RC": 1, None: 2}[kind],
        int(number or 0),
    )


def select_tags(version: str, versions: list[dict[str, str]]) -> list[str]:
    release_key = version_key(version)
    if release_key is None:
        raise ValueError(f"Unsupported version format: {version}")

    existing_keys = [
        key
        for key in (version_key(entry["version"]) for entry in versions)
        if key is not None
    ]
    tags = []
    if release_key[3] == 2 and all(
        release_key >= key for key in existing_keys if key[3] == 2
    ):
        tags.append("stable")
    if all(release_key >= key for key in existing_keys):
        tags.append("latest")
    return tags


def main() -> None:
    version, versions_path = sys.argv[1:]
    versions = json.loads(Path(versions_path).read_text())
    try:
        tags = select_tags(version, versions)
    except ValueError as error:
        raise SystemExit(str(error)) from error
    print(", ".join(tags))


if __name__ == "__main__":
    main()
