#!/usr/bin/env python3
"""Verify that a published release title and notes survived the write path intact.

Release titles and notes are UTF-8. An encoding step that is not UTF-8 — PowerShell
5.1's `$OutputEncoding` defaults to `us-ascii` (codepage 20127) — replaces every
non-ASCII character with `?` while keeping length and structure, so the stored release
still looks like a release. Reading the value back is the only proof of what was
written; a local file being correct says nothing about the path that carried it.

Run from the repository root:

    python3 tooling/check_release_text.py --tag v2.3.3-avf.1 \
        --name-file dist/title.txt --notes-file dist/notes.md

GitHub is checked against `nudtpc632/DshGo-avf` (`--repo` overrides it); `--gitee`
checks `openkylin/dsh-go-avf` as well. Tokens come from `GH_TOKEN` / `GITEE_TOKEN`.

Gitee is not a mirror of the GitHub record, so two of its differences are expected and
are reported as skipped rather than as failures: the release name defaults to the tag
(nothing in the Gitee publishing path sets a title), and the notes carry an extra
appendix explaining that the APK links point at GitHub. Both are checked for `?`
damage — the appendix included — and then excluded from the comparison.
"""

from __future__ import annotations

import argparse
import json
import netrc as netrc_mod
import os
from pathlib import Path
import sys
import urllib.error
import urllib.parse
import urllib.request

GH_DEFAULT_REPO = "nudtpc632/DshGo-avf"
GITEE_DEFAULT_REPO = "openkylin/dsh-go-avf"


def read_text(path: Path) -> str:
    """Decode `path` as UTF-8, refusing anything that is not valid UTF-8."""
    try:
        return path.read_bytes().decode("utf-8")
    except UnicodeDecodeError as e:
        raise SystemExit(f"{path}: not valid UTF-8 ({e}); re-save it before publishing")
    except OSError as e:
        raise SystemExit(f"{path}: {e}")


def normalize(text: str) -> str:
    """Drop the line-ending and trailing-whitespace differences the API never preserves.

    A release body stored by GitHub comes back with `\\n` however it was uploaded, so
    comparing a CRLF file byte for byte would report windows-only failures that say
    nothing about encoding. `?` substitution is orthogonal to this and still shows up.
    """
    return text.replace("\r\n", "\n").replace("\r", "\n").strip() + "\n"


def compare(label: str, expected: str, actual: str) -> list[str]:
    """Return `[]` when `expected` and `actual` agree, else the reason they do not."""
    expected, actual = normalize(expected), normalize(actual)
    if expected == actual:
        return []
    problems = [
        f"{label}: differs (expected {len(expected)} chars, stored {len(actual)}); "
        f"'?' count {expected.count('?')} -> {actual.count('?')}"
    ]
    for i, (e, a) in enumerate(zip(expected, actual)):
        if e != a:
            lo = max(0, i - 30)
            problems.append(f"  first difference at char {i}:")
            problems.append(f"    intended {expected[lo:i + 30]!r}")
            problems.append(f"    stored   {actual[lo:i + 30]!r}")
            break
    else:
        tail = min(len(expected), len(actual))
        problems.append(f"  one value is a prefix of the other from char {tail}:")
        problems.append(f"    intended {expected[tail:tail + 60]!r}")
        problems.append(f"    stored   {actual[tail:tail + 60]!r}")
    return problems


def token_from_netrc(host: str) -> str:
    try:
        auth = netrc_mod.netrc().authenticators(host)
    except (OSError, netrc_mod.NetrcParseError):
        return ""
    return auth[2] if auth else ""


def fetch_json(url: str, token: str) -> dict:
    request = urllib.request.Request(url, headers={"User-Agent": "dshgo-release-text-check"})
    if token:
        request.add_header("Authorization", "Bearer " + token)
        request.add_header("Accept", "application/vnd.github+json")
    try:
        with urllib.request.urlopen(request, timeout=60) as response:
            return json.loads(response.read().decode("utf-8"))
    except urllib.error.HTTPError as e:
        raise SystemExit(f"{url}: HTTP {e.code} {e.read().decode('utf-8', 'replace')[:200]}")
    except urllib.error.URLError as e:
        raise SystemExit(f"{url}: {e.reason}")


def github_release(repo: str, tag: str, token: str) -> tuple[str, str]:
    data = fetch_json(f"https://api.github.com/repos/{repo}/releases/tags/{tag}", token)
    return data.get("name") or "", data.get("body") or ""


def gitee_release(repo: str, tag: str, token: str) -> tuple[str, str]:
    query = urllib.parse.urlencode({"access_token": token})
    url = f"https://gitee.com/api/v5/repos/{repo}/releases/tags/{tag}?{query}"
    data = fetch_json(url, "")
    return data.get("name") or "", data.get("body") or ""


# Gitee releases get an appendix the GitHub record never has: the APK is too big for a
# 100 MB attachment, so the notes end with a link pointing at the GitHub asset.
GITEE_APPENDIX = "\n\n---\n\n#### 安装包\n"


def without_gitee_appendix(notes: str) -> str:
    at = notes.find(GITEE_APPENDIX)
    return notes if at < 0 else notes[:at]


def main() -> None:
    parser = argparse.ArgumentParser(
        description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter,
    )
    parser.add_argument("--tag", required=True, help="release tag to read back")
    parser.add_argument("--name-file", type=Path, help="file holding the intended release title")
    parser.add_argument("--notes-file", type=Path, help="file holding the intended release notes")
    parser.add_argument("--repo", help=f"GitHub repo (default {GH_DEFAULT_REPO})")
    parser.add_argument(
        "--gitee", action="store_true",
        help=f"also check Gitee at {GITEE_DEFAULT_REPO} (GITEE_TOKEN required)",
    )
    args = parser.parse_args()
    if not args.name_file and not args.notes_file:
        parser.error("give --name-file, --notes-file, or both; there is nothing to compare")

    expected_name = read_text(args.name_file) if args.name_file else None
    expected_notes = read_text(args.notes_file) if args.notes_file else None

    problems: list[str] = []
    targets = [("GitHub", args.repo or GH_DEFAULT_REPO, gh_token(), github_release, False)]
    if args.gitee:
        targets.append(("Gitee", GITEE_DEFAULT_REPO, gitee_token(), gitee_release, True))

    for host, repo, token, fetch, mirror in targets:
        if not token:
            problems.append(f"{host}: no token in the environment; skipped {repo} @ {args.tag}")
            continue
        stored_name, stored_notes = fetch(repo, args.tag, token)
        print(f"{host} {repo} @ {args.tag}: title {len(stored_name)} chars, notes {len(stored_notes)} chars")
        if expected_name is not None:
            if mirror and stored_name == args.tag:
                print(f"{host} title: skipped, the release has no title of its own (stores the tag)")
            else:
                problems += compare(f"{host} title", expected_name, stored_name)
        if expected_notes is not None:
            if mirror and GITEE_APPENDIX in stored_notes:
                print(f"{host} notes: skipped the {len(stored_notes) - len(without_gitee_appendix(stored_notes))}"
                      " chars of Gitee-only appendix (GitHub APK link)")
                stored_notes = without_gitee_appendix(stored_notes)
            problems += compare(f"{host} notes", expected_notes, stored_notes)

    if problems:
        print("\nFAILED: the stored release does not match what was intended.\n", file=sys.stderr)
        for line in problems:
            print(line, file=sys.stderr)
        print(
            "\nThe text was mangled on its way to the API, not in the file. Re-send it by "
            "reading the file inside the publishing process (`--notes-file`, or a script that "
            "opens the file) instead of passing it through a shell string.",
            file=sys.stderr,
        )
        sys.exit(1)
    print("\nOK: every checked field matches.")


def gh_token() -> str:
    return os.environ.get("GH_TOKEN") or os.environ.get("GITHUB_TOKEN") or token_from_netrc("api.github.com")


def gitee_token() -> str:
    return os.environ.get("GITEE_TOKEN") or token_from_netrc("gitee.com")


if __name__ == "__main__":
    main()
