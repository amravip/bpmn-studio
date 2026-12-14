#!/usr/bin/env bash
# Stages a built p2 repository into a static-site tree served by GitHub Pages / Cloudflare Pages.
#
#   releng/publish-p2-site.sh <built-p2-dir> <site-dir> <version> [site-base-url]
#
# Resulting layout (existing versions in <site-dir> are kept):
#   updates/<version>/   immutable p2 repository for that release
#   updates/latest/      copy of the newest release (the URL users and Marketplace point at)
#   updates/             p2 composite of every released version (lets users pick older ones)
#   index.html           human-readable landing page, also copied into updates/, updates/latest/ and
#                        updates/<version>/; .nojekyll disables Jekyll on GitHub Pages
set -euo pipefail

SRC=${1:?built p2 repository directory, e.g. repository/target/repository}
SITE=${2:?site directory}
VERSION=${3:?release version X.Y.Z}
BASE_URL=${4:-}

[[ "$VERSION" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] || { echo "Version must be X.Y.Z, got '$VERSION'" >&2; exit 1; }
[[ -f "$SRC/content.jar" || -f "$SRC/content.xml.xz" || -f "$SRC/content.xml" ]] || { echo "No p2 metadata in $SRC" >&2; exit 1; }

UPDATES="$SITE/updates"
mkdir -p "$UPDATES"
rm -rf "$UPDATES/$VERSION" "$UPDATES/latest"
cp -R "$SRC" "$UPDATES/$VERSION"
cp -R "$SRC" "$UPDATES/latest"
touch "$SITE/.nojekyll"

# All released versions, ascending (only X.Y.Z directories; 'latest' is excluded).
mapfile -t VERSIONS < <(find "$UPDATES" -mindepth 1 -maxdepth 1 -type d -printf '%f\n' \
  | grep -E '^[0-9]+\.[0-9]+\.[0-9]+$' | sort -t. -k1,1n -k2,2n -k3,3n)

TS=$(( $(date +%s) * 1000 ))
write_composite() { # $1=file $2=processing-instruction $3=repository type
  {
    echo "<?xml version='1.0' encoding='UTF-8'?>"
    echo "<?$2 version='1.0.0'?>"
    echo "<repository name='BPMN Studio for Eclipse' type='$3' version='1.0.0'>"
    echo "  <properties size='2'>"
    echo "    <property name='p2.timestamp' value='$TS'/>"
    echo "    <property name='p2.atomic.composite.loading' value='true'/>"
    echo "  </properties>"
    echo "  <children size='${#VERSIONS[@]}'>"
    for v in "${VERSIONS[@]}"; do echo "    <child location='$v'/>"; done
    echo "  </children>"
    echo "</repository>"
  } > "$1"
}
write_composite "$UPDATES/compositeContent.xml" compositeMetadataRepository \
  org.eclipse.equinox.internal.p2.metadata.repository.CompositeMetadataRepository
write_composite "$UPDATES/compositeArtifacts.xml" compositeArtifactRepository \
  org.eclipse.equinox.internal.p2.artifact.repository.CompositeArtifactRepository
printf 'version=1\nmetadata.repository.factory.order=compositeContent.xml,\\!\nartifact.repository.factory.order=compositeArtifacts.xml,\\!\n' \
  > "$UPDATES/p2.index"

LATEST_URL="${BASE_URL%/}/updates/latest/"
ALL_URL="${BASE_URL%/}/updates/"
{
  cat <<HTML
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>BPMN Studio for Eclipse - Update Site</title>
<style>
  body { font: 16px/1.5 system-ui, sans-serif; max-width: 46rem; margin: 3rem auto; padding: 0 1rem; color: #1f2328; }
  code { background: #f2f4f6; padding: .15rem .35rem; border-radius: 4px; word-break: break-all; }
  li { margin: .25rem 0; }
</style>
</head>
<body>
<h1>BPMN Studio for Eclipse</h1>
<p>This is an Eclipse p2 update site. It is meant to be used from inside Eclipse, not browsed.</p>
<h2>Install</h2>
<ol>
  <li>In Eclipse 2025-03 or newer (Java 21), open <b>Help &gt; Install New Software...</b></li>
  <li>In <b>Work with</b>, paste <code>${LATEST_URL}</code> and press Enter.</li>
  <li>Select <b>BPMN Studio - Core Modeler</b> and any runtime extensions you need, then finish and restart.</li>
</ol>
<p>Or install from the <a href="https://marketplace.eclipse.org/content/bpmn-studio">Eclipse Marketplace</a>. Documentation, source code and issue tracker: <a href="https://github.com/amravip/bpmn-studio">github.com/amravip/bpmn-studio</a>.</p>
<p>Latest version: <b>${VERSION}</b>. To choose an older version, use <code>${ALL_URL}</code> and clear <i>Show only the latest versions</i>.</p>
<h2>Versions</h2>
<ul>
HTML
  for ((i=${#VERSIONS[@]}-1; i>=0; i--)); do
    echo "  <li><code>${BASE_URL%/}/updates/${VERSIONS[$i]}/</code></li>"
  done
  cat <<HTML
</ul>
<p>Licensed under the Apache License 2.0. Bundles bpmn-js under the bpmn.io License.</p>
</body>
</html>
HTML
} > "$SITE/index.html"
# The same page in every update-site folder, so a browser opening the URL from a listing or the docs
# gets this page instead of a 404 (p2 ignores index.html).
cp "$SITE/index.html" "$UPDATES/index.html"
cp "$SITE/index.html" "$UPDATES/latest/index.html"
cp "$SITE/index.html" "$UPDATES/$VERSION/index.html"

echo "Staged $VERSION into $SITE (versions: ${VERSIONS[*]})"
