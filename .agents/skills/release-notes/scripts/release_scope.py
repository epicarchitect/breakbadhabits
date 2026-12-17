#!/usr/bin/env python3
"""Auto-detect the release scope shared by release-notes and release-audit.

Owned by the release-notes skill; release-audit calls the same script for its change scope.
Signal: the last commit that raised versionCode in android-app/build.gradle.kts.
Scope: relevant app changes in commits after that boundary plus working-tree changes.
Non-app paths (.agents, skills, docs, design, build outputs, etc.) are excluded.

Usage:
    release_scope.py [--repo PATH] [--base REF] [--json]
"""
import argparse
import json
import os
import re
import subprocess
import sys

VERSION_FILE = "android-app/build.gradle.kts"
VERSION_CODE_RE = re.compile(r"versionCode\s*=\s*(\d+)")
VERSION_NAME_RE = re.compile(r'versionName\s*=\s*"([^"]+)"')
RELEVANT_PATHS = [
    "android-app",
    "multiplatform",
    "detekt-rules-custom",
    "gradle",
    "config",
    "store-listing",
    "ios-app",
    "build.gradle.kts",
    "settings.gradle.kts",
    "gradle.properties",
]


def die(message):
    sys.stderr.write("ERROR: %s\n" % message)
    sys.exit(2)


def git(repo, *args, allow_fail=False):
    result = subprocess.run(
        ["git", "-C", repo, *args], capture_output=True, text=True
    )
    if result.returncode != 0:
        if allow_fail:
            return None
        die("git %s failed: %s" % (" ".join(args), result.stderr.strip()))
    return result.stdout.rstrip("\n")


def lines(value):
    if not value:
        return []
    return [line for line in value.splitlines() if line.strip()]


def parse_version_code(text):
    if not text:
        return None
    match = VERSION_CODE_RE.search(text)
    return int(match.group(1)) if match else None


def parse_version_name(text):
    if not text:
        return None
    match = VERSION_NAME_RE.search(text)
    return match.group(1) if match else None


def show_file(repo, rev, path):
    return git(repo, "show", "%s:%s" % (rev, path), allow_fail=True)


def worktree_version(repo):
    path = os.path.join(repo, VERSION_FILE)
    if not os.path.isfile(path):
        die("version file not found: %s" % path)
    with open(path, "r", encoding="utf-8") as handle:
        text = handle.read()
    return parse_version_code(text), parse_version_name(text)


def commit_info(repo, rev):
    raw = git(repo, "log", "-1", "--format=%H%x09%as%x09%s", rev)
    parts = raw.split("\t", 2)
    if len(parts) != 3:
        return {"hash": rev, "short": rev[:8], "date": "", "subject": ""}
    return {
        "hash": parts[0],
        "short": parts[0][:8],
        "date": parts[1],
        "subject": parts[2],
    }


def find_version_raise(repo):
    commits = lines(git(repo, "log", "--format=%H", "--", VERSION_FILE))
    for commit in commits:
        current = parse_version_code(show_file(repo, commit, VERSION_FILE))
        parent = git(repo, "rev-parse", "%s^" % commit, allow_fail=True)
        if not parent:
            continue
        previous = parse_version_code(show_file(repo, parent, VERSION_FILE))
        if current is not None and previous is not None and current > previous:
            info = commit_info(repo, commit)
            info["signal"] = "last commit that raised versionCode (%d -> %d)" % (
                previous,
                current,
            )
            info["version_raise_from"] = previous
            info["version_raise_to"] = current
            return info
    return None


def find_tag_boundary(repo):
    tags = lines(git(repo, "tag", "--merged", "HEAD", "--sort=-creatordate", allow_fail=True))
    for tag in tags:
        if not re.search(r"\d+\.\d+", tag):
            continue
        commit = git(repo, "rev-parse", "%s^{commit}" % tag, allow_fail=True)
        if commit:
            info = commit_info(repo, commit)
            info["signal"] = "latest reachable release-like tag %s (no versionCode raise found)" % tag
            return info
    return None


def find_upstream_boundary(repo):
    upstream = git(
        repo, "rev-parse", "--abbrev-ref", "--symbolic-full-name", "@{upstream}", allow_fail=True
    )
    if not upstream:
        return None
    base = git(repo, "merge-base", "HEAD", upstream, allow_fail=True)
    if not base:
        return None
    info = commit_info(repo, base)
    info["signal"] = "merge-base with upstream %s (no versionCode raise found)" % upstream
    return info


def detect_boundary(repo, explicit_base):
    if explicit_base:
        commit = git(repo, "rev-parse", "%s^{commit}" % explicit_base)
        info = commit_info(repo, commit)
        info["signal"] = "explicit --base %s" % explicit_base
        return info
    raise_info = find_version_raise(repo)
    if raise_info:
        return raise_info
    for finder in (find_tag_boundary, find_upstream_boundary):
        info = finder(repo)
        if info:
            return info
    head = commit_info(repo, "HEAD")
    head["signal"] = "fallback HEAD (no versionCode raise, tag or upstream found)"
    return head


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--repo", default=".")
    parser.add_argument("--base", default="")
    parser.add_argument("--json", action="store_true")
    args = parser.parse_args()

    repo = git(args.repo, "rev-parse", "--show-toplevel")
    paths = [path for path in RELEVANT_PATHS if os.path.exists(os.path.join(repo, path))]
    if not paths:
        die("no relevant app paths found in %s" % repo)

    boundary = detect_boundary(repo, args.base)
    boundary_hash = boundary["hash"]

    commits_raw = git(
        repo,
        "log",
        "--format=%H%x09%as%x09%s",
        "%s..HEAD" % boundary_hash,
        "--",
        *paths,
    )
    commits = []
    for line in lines(commits_raw):
        parts = line.split("\t", 2)
        if len(parts) == 3:
            commits.append({
                "hash": parts[0],
                "short": parts[0][:8],
                "date": parts[1],
                "subject": parts[2],
            })

    commit_files = sorted(set(lines(git(
        repo, "diff", "--name-only", "%s..HEAD" % boundary_hash, "--", *paths
    ))))
    tracked_worktree = lines(git(repo, "diff", "--name-only", "HEAD", "--", *paths))
    untracked_worktree = lines(git(repo, "ls-files", "--others", "--exclude-standard", "--", *paths))
    worktree_files = sorted(set(tracked_worktree) | set(untracked_worktree))

    all_files = set(lines(git(repo, "diff", "--name-only", "%s..HEAD" % boundary_hash)))
    all_files.update(lines(git(repo, "diff", "--name-only", "HEAD")))
    all_files.update(lines(git(repo, "ls-files", "--others", "--exclude-standard")))
    relevant = set(commit_files) | set(worktree_files)
    ignored_files = sorted(all_files - relevant)

    working_code, working_name = worktree_version(repo)
    head_text = show_file(repo, "HEAD", VERSION_FILE)
    head_code = parse_version_code(head_text)
    head_name = parse_version_name(head_text)
    has_changes = bool(commits or commit_files or worktree_files)

    data = {
        "repo": repo,
        "boundary": boundary,
        "versions": {
            "working_version_code": working_code,
            "working_version_name": working_name,
            "head_version_code": head_code,
            "head_version_name": head_name,
        },
        "commits": commits,
        "commit_files": commit_files,
        "worktree_files": worktree_files,
        "ignored_files": ignored_files,
        "has_relevant_changes": has_changes,
    }

    if args.json:
        print(json.dumps(data, ensure_ascii=False, indent=2))
        return 0

    print("Release scope (auto-detected)")
    print("Repo: %s" % repo)
    print("Boundary: %s %s (%s)" % (
        boundary["short"], boundary["subject"], boundary["date"]
    ))
    print("Signal: %s" % boundary["signal"])
    print("Version: working versionCode=%s versionName=%s; HEAD versionCode=%s versionName=%s" % (
        working_code, working_name, head_code, head_name
    ))
    print("")
    print("Commits after boundary touching app paths (%d):" % len(commits))
    for commit in commits:
        print("  %s %s %s" % (commit["short"], commit["date"], commit["subject"]))
    if not commits:
        print("  (none)")
    print("")
    print("Changed app files in commits (%d):" % len(commit_files))
    for path in commit_files:
        print("  %s" % path)
    if not commit_files:
        print("  (none)")
    print("")
    print("Changed app files in working tree (%d):" % len(worktree_files))
    for path in worktree_files:
        print("  %s" % path)
    if not worktree_files:
        print("  (none)")
    print("")
    print("Ignored non-app paths (%d):" % len(ignored_files))
    for path in ignored_files[:30]:
        print("  %s" % path)
    if len(ignored_files) > 30:
        print("  ... and %d more" % (len(ignored_files) - 30))
    if not ignored_files:
        print("  (none)")
    print("")
    if has_changes:
        print("SCOPE: %s..HEAD + working tree; %d commit(s), %d commit file(s), %d worktree file(s)" % (
            boundary["short"], len(commits), len(commit_files), len(worktree_files)
        ))
    else:
        print("NO_RELEVANT_APP_CHANGES: no app changes after boundary %s and no working-tree app changes" % boundary["short"])
    return 0


if __name__ == "__main__":
    sys.exit(main())
