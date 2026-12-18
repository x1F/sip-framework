#!/usr/bin/env bash
#
# Builds the documentation site into site/, exactly as the publish workflow does.
#
# Requirements: Python with the locked packages from tools/docs/requirements.txt, and Java 21 or newer
# on the PATH. The pinned PlantUML jar is downloaded into .cache/plantuml/ on first use and its
# checksum is verified on every run. Extra arguments are passed on to `mkdocs build`.
#
# MKDOCS_CONFIG selects the MkDocs config (default: mkdocs.yml). To build the documentation snapshot
# of the next release: MKDOCS_CONFIG=mkdocs-snapshot.yml tools/docs/build-docs.sh
#
# The build fails on any mkdocs warning (--strict) and on any PlantUML error: a diagram with a
# syntax error does not fail --strict on its own, it only logs an error and embeds an error image.

set -euo pipefail

PLANTUML_VERSION="1.2026.8"
PLANTUML_SHA256="0f77e5f769836b3dee340e207fe497c3e4c43e973d559e3c306915da9c32e34c"
PLANTUML_URL="https://repo1.maven.org/maven2/net/sourceforge/plantuml/plantuml/${PLANTUML_VERSION}/plantuml-${PLANTUML_VERSION}.jar"

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
cd "$ROOT_DIR"

MKDOCS_CONFIG="${MKDOCS_CONFIG:-mkdocs.yml}"
[ -f "$MKDOCS_CONFIG" ] || { echo "build-docs: ${MKDOCS_CONFIG} not found" >&2; exit 1; }
DOCS_DIR="$(sed -n "s/^docs_dir:[[:space:]]*['\"]\{0,1\}\([^'\"]*\)['\"]\{0,1\}[[:space:]]*$/\1/p" "$MKDOCS_CONFIG")"
DOCS_DIR="${DOCS_DIR:-docs}"

# Relative to ROOT_DIR on purpose: plantuml_markdown splits the command on spaces.
JAR=".cache/plantuml/plantuml-${PLANTUML_VERSION}.jar"

fail() {
  echo "build-docs: $*" >&2
  exit 1
}

sha256_of() {
  if command -v sha256sum >/dev/null 2>&1; then
    sha256sum "$1" | cut -d ' ' -f 1
  else
    shasum -a 256 "$1" | cut -d ' ' -f 1
  fi
}

command -v java >/dev/null 2>&1 || fail "java not found on the PATH (Java 21 or newer is needed for PlantUML)"
command -v mkdocs >/dev/null 2>&1 || fail "mkdocs not found; run: pip install -r tools/docs/requirements.txt"

if [ ! -f "$JAR" ]; then
  echo "build-docs: downloading PlantUML ${PLANTUML_VERSION}"
  mkdir -p "$(dirname "$JAR")"
  curl --fail --silent --show-error --location --output "${JAR}.part" "$PLANTUML_URL"
  actual="$(sha256_of "${JAR}.part")"
  if [ "$actual" != "$PLANTUML_SHA256" ]; then
    rm -f "${JAR}.part"
    fail "downloaded PlantUML jar has sha256 ${actual}, expected ${PLANTUML_SHA256}"
  fi
  mv "${JAR}.part" "$JAR"
fi

actual="$(sha256_of "$JAR")"
[ "$actual" = "$PLANTUML_SHA256" ] \
  || fail "${JAR} has sha256 ${actual}, expected ${PLANTUML_SHA256}; delete it to download it again"

# Published as pages of the site; both copies are git-ignored. LICENSE is plain text, so it gets
# a title and a text fence to follow the style guide's heading and fence rules.
{
  printf '# License\n\n```text\n'
  cat LICENSE
  printf '```\n'
} > "${DOCS_DIR}/license.md"
cp CHANGELOG.md "${DOCS_DIR}/changelog.md"

export PLANTUML_CMD="java -Djava.awt.headless=true -jar ${JAR}"

log="$(mktemp)"
trap 'rm -f "$log"' EXIT

mkdocs build --strict --config-file "$MKDOCS_CONFIG" "$@" 2>&1 | tee "$log"

if grep -q '\[plantuml_markdown\] Error' "$log"; then
  fail "PlantUML reported an error (see the log above)"
fi
