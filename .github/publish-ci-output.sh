#!/bin/bash
# Puts the files of a CI job into its own folder of the ci-output branch, on top of what is already there.
set -e
JOB="$1"
SOURCE="$(cd "$2" && pwd)"
REMOTE="https://x-access-token:${GITHUB_TOKEN}@github.com/${GITHUB_REPOSITORY}.git"
WORK="$(mktemp -d)"
cd "$WORK"
if git clone -q --depth 1 --branch ci-output "$REMOTE" branch 2>/dev/null; then
  cd branch
else
  mkdir branch && cd branch && git init -q -b ci-output
fi
rm -rf "$JOB"
mkdir -p "$JOB"
cp -r "$SOURCE"/. "$JOB"/
echo "${GITHUB_SHA}" > "$JOB/commit.txt"
git add -A
git -c user.name="github-actions" -c user.email="github-actions@users.noreply.github.com" commit -q -m "${JOB} output for ${GITHUB_SHA}"
for attempt in 1 2 3; do
  git push -q "$REMOTE" HEAD:ci-output && exit 0
  git pull -q --rebase "$REMOTE" ci-output
done
exit 1
