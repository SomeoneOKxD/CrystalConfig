#!/usr/bin/env python3
"""Validate the explicit per-version Gradle task wiring without Gradle.

The source of truth for the version list is settings.gradle. This check
prevents a version being added to Stonecutter but omitted from our release
aggregation or tester CI matrix, and blocks obsolete Stonecutter 0.6 task APIs.
"""
from pathlib import Path
import re

root = Path(__file__).resolve().parents[1]
settings = (root / "settings.gradle").read_text(encoding="utf-8")
root_build = (root / "build.gradle").read_text(encoding="utf-8")
controller = (root / "crystal-config/stonecutter.gradle.kts").read_text(encoding="utf-8")
node_build = (root / "crystal-config/build.gradle.kts").read_text(encoding="utf-8")

settings_match = re.search(r"versions\(\s*([^)]*)\)", settings)
root_match = re.search(r"def crystalConfigVersions\s*=\s*\[([^]]*)\]", root_build)
assert settings_match and root_match, "Missing Stonecutter or aggregator version lists"
parse_versions = lambda s: re.findall(r"['\"](26\.\d+)['\"]", s)
configured = parse_versions(settings_match.group(1))
aggregated = parse_versions(root_match.group(1))
assert configured and len(configured) == len(set(configured)), f"Invalid Stonecutter versions: {configured}"
assert configured == aggregated, f"Aggregation differs from Stonecutter: {configured} != {aggregated}"

# The tester has its own Stonecutter tree and per-version CI build matrix.
# Neither may omit a version that the library supports.
tester_settings_match = re.search(r"create\(['\"]config-tester['\"]\)\s*\{\s*versions\(\s*([^)]*)\)", settings)
assert tester_settings_match, "Missing config-tester Stonecutter version list"
tester_configured = parse_versions(tester_settings_match.group(1))
assert tester_configured == configured, f"Tester versions differ from library: {tester_configured} != {configured}"
tester_workflow = (root / ".github/workflows/test-config-tester.yml").read_text(encoding="utf-8")
matrix_match = re.search(r"(?m)^\s*minecraft:\s*\[([^]]*)\]\s*$", tester_workflow)
assert matrix_match, "Missing config-tester CI version matrix"
matrix = parse_versions(matrix_match.group(1))
assert matrix == tester_configured, f"Tester CI matrix differs from Stonecutter: {matrix} != {tester_configured}"

for removed_api in ("registerChiseled", "stonecutter.chiseled", "ofTask("):
    # Ignore comments in the controller, search code lines only.
    active_controller = "\n".join(x for x in controller.splitlines() if not x.lstrip().startswith("//"))
    assert removed_api not in active_controller, f"Removed Stonecutter API still used: {removed_api}"
assert "stonecutter active \"26.1\"" in controller, "Incorrect checked-in version"
assert ':crystal-config:chiseled' not in root_build
assert ':crystal-config:${version}:buildAndCollect' in root_build
assert ':crystal-config:${version}:publishToMavenLocal' in root_build
assert 'register<Copy>("buildAndCollect")' in node_build
assert 'create<MavenPublication>("versioned")' in node_build

# Both CI entry points delegate to the same executable install script. Check
# their actual command lines, then check the Gradle invocation in that script.
entrypoints = {
    "jitpack.yml": "- bash tools/jitpack_install.sh",
    ".github/workflows/build-mod.yml": "run: bash tools/jitpack_install.sh",
}
for path, command in entrypoints.items():
    value = (root / path).read_text(encoding="utf-8")
    assert "chiseledPublishToMavenLocal" not in value, f"Obsolete task in {path}"
    assert command in (line.strip() for line in value.splitlines()), f"Shared JitPack install command missing in {path}"

path = "tools/jitpack_install.sh"
install = (root / path).read_text(encoding="utf-8")
assert "chiseledPublishToMavenLocal" not in install, f"Obsolete task in {path}"
commands = {line.strip() for line in install.splitlines()}
assert "./gradlew --no-daemon buildModWithSources publishModToMavenLocal --stacktrace" in commands, \
    f"Build/publication command missing in {path}"
assert '"$PYTHON" tools/verify_release_artifacts.py --mod-version "$MOD_VERSION" --maven-version "$VERSION"' in commands, \
    f"Maven artifact verification missing in {path}"

path = "docs/DISTRIBUTION.md"
value = (root / path).read_text(encoding="utf-8")
assert "chiseledPublishToMavenLocal" not in value, f"Obsolete task in {path}"
assert "publishModToMavenLocal" in value, f"New publication task missing in {path}"
print("Gradle task wiring OK: " + ", ".join(configured))
