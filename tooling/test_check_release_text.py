"""Unit tests for tooling/check_release_text.py.

Run either:
    python3 -m unittest tooling/test_check_release_text.py
    python3 -m unittest discover -s tooling -p 'test_*.py'
"""

from __future__ import annotations

import contextlib
import io
import os
from pathlib import Path
import sys
import tempfile
import unittest
from unittest import mock

TOOLING_DIR = Path(__file__).resolve().parent
if str(TOOLING_DIR) not in sys.path:
    sys.path.insert(0, str(TOOLING_DIR))

import check_release_text as check  # noqa: E402

TITLE = "v2.3.3-avf.1 · 同步上游 2.3.3（提示缓存前缀 + Skydive 握手）"
NOTES = "> 安装包：`dsh-go-2.3.3-avf.1-arm64.apk`\n\n同步上游 `2.3.3`。\n"


class _TempFiles:
    def __init__(self, case: unittest.TestCase) -> None:
        td = tempfile.TemporaryDirectory()
        case.addCleanup(td.cleanup)
        self.root = Path(td.name)

    def write(self, name: str, text: str, encoding: str = "utf-8") -> Path:
        path = self.root / name
        path.write_bytes(text.encode(encoding))
        return path


class CompareTest(unittest.TestCase):
    def test_identical_text_has_no_complaint(self) -> None:
        self.assertEqual(check.compare("title", TITLE, TITLE), [])

    def test_crlf_and_trailing_newline_are_not_differences(self) -> None:
        self.assertEqual(check.compare("notes", NOTES, NOTES.replace("\n", "\r\n")), [])
        self.assertEqual(check.compare("title", TITLE + "\n", TITLE), [])

    def test_question_mark_substitution_is_reported_at_its_first_character(self) -> None:
        mangled = TITLE.replace("同步", "??")
        problems = check.compare("title", TITLE, mangled)
        self.assertTrue(problems)
        self.assertIn("'?' count 0 -> 2", problems[0])
        self.assertTrue(any(f"first difference at char {TITLE.index('同步')}" in line for line in problems))
        self.assertTrue(any("同步" in line for line in problems))

    def test_shortened_value_is_reported_at_the_cut(self) -> None:
        problems = check.compare("notes", NOTES, NOTES[:20])
        self.assertTrue(problems)
        self.assertTrue(any("first difference at char" in line for line in problems))

    def test_value_truncated_at_a_line_boundary_is_reported_as_prefix(self) -> None:
        problems = check.compare("notes", "第一段\n第二段\n", "第一段\n")
        self.assertTrue(problems)
        self.assertTrue(any("prefix of the other" in line for line in problems))


class ReadTextTest(unittest.TestCase):
    def test_refuses_a_file_that_is_not_utf8(self) -> None:
        files = _TempFiles(self)
        path = files.write("gbk.txt", TITLE, encoding="gbk")
        with self.assertRaises(SystemExit) as caught:
            check.read_text(path)
        self.assertIn("not valid UTF-8", str(caught.exception))

    def test_missing_file_reports_its_path(self) -> None:
        files = _TempFiles(self)
        with self.assertRaises(SystemExit) as caught:
            check.read_text(files.root / "absent.txt")
        self.assertIn("absent.txt", str(caught.exception))


class GiteeMirrorTest(unittest.TestCase):
    def test_appendix_is_cut_where_gitee_adds_its_apk_link(self) -> None:
        self.assertEqual(check.without_gitee_appendix(NOTES + check.GITEE_APPENDIX + "链接\n"), NOTES)
        self.assertEqual(check.without_gitee_appendix(NOTES), NOTES)


class MainTest(unittest.TestCase):
    def setUp(self) -> None:
        self.files = _TempFiles(self)
        self.title = self.files.write("title.txt", TITLE + "\n")
        self.notes = self.files.write("notes.md", NOTES.replace("\n", "\r\n"))

    def run_main(self, argv: list[str], stored: tuple[str, str], token: str = "t",
                 fetch=None) -> tuple[int, str, str]:
        stdout, stderr = io.StringIO(), io.StringIO()
        with mock.patch.object(sys, "argv", ["check_release_text.py", *argv]), \
             mock.patch.object(check, "gh_token", return_value=token), \
             mock.patch.object(check, "github_release", fetch or (lambda *a: stored)), \
             contextlib.redirect_stdout(stdout), contextlib.redirect_stderr(stderr):
            try:
                check.main()
            except SystemExit as e:
                return int(e.code or 0), stdout.getvalue(), stderr.getvalue()
        return 0, stdout.getvalue(), stderr.getvalue()

    def test_matching_release_exits_zero(self) -> None:
        code, out, err = self.run_main(
            ["--tag", "v2.3.3-avf.1", "--name-file", str(self.title), "--notes-file", str(self.notes)],
            (TITLE, NOTES),
        )
        self.assertEqual(code, 0, err)
        self.assertIn("OK: every checked field matches", out)

    def test_mangled_release_exits_one_and_names_the_field(self) -> None:
        code, _, err = self.run_main(
            ["--tag", "v2.3.3-avf.1", "--name-file", str(self.title)],
            (TITLE.replace("同步", "??"), NOTES),
        )
        self.assertEqual(code, 1)
        self.assertIn("GitHub title: differs", err)

    def test_missing_token_fails_instead_of_reporting_success(self) -> None:
        code, _, err = self.run_main(
            ["--tag", "v2.3.3-avf.1", "--name-file", str(self.title)],
            (TITLE, NOTES),
            token="",
        )
        self.assertEqual(code, 1)
        self.assertIn("no token in the environment", err)

    def test_requires_at_least_one_comparison(self) -> None:
        stderr = io.StringIO()
        with mock.patch.object(sys, "argv", ["check_release_text.py", "--tag", "v2.3.3-avf.1"]), \
             contextlib.redirect_stderr(stderr):
            with self.assertRaises(SystemExit) as caught:
                check.main()
        self.assertEqual(caught.exception.code, 2)
        self.assertIn("nothing to compare", stderr.getvalue())

    def run_with_gitee(self, stored_gitee: tuple[str, str]) -> tuple[int, str, str]:
        stdout, stderr = io.StringIO(), io.StringIO()
        argv = ["check_release_text.py", "--tag", "v2.3.3-avf.1",
                "--name-file", str(self.title), "--notes-file", str(self.notes), "--gitee"]
        with mock.patch.object(sys, "argv", argv), \
             mock.patch.object(check, "gh_token", return_value="t"), \
             mock.patch.object(check, "gitee_token", return_value="t"), \
             mock.patch.object(check, "github_release", return_value=(TITLE, NOTES)), \
             mock.patch.object(check, "gitee_release", return_value=stored_gitee), \
             contextlib.redirect_stdout(stdout), contextlib.redirect_stderr(stderr):
            try:
                check.main()
            except SystemExit as e:
                return int(e.code or 0), stdout.getvalue(), stderr.getvalue()
        return 0, stdout.getvalue(), stderr.getvalue()

    def test_gitee_untitled_release_and_appendix_are_not_failures(self) -> None:
        code, out, err = self.run_with_gitee(
            ("v2.3.3-avf.1", NOTES + check.GITEE_APPENDIX + "只放 GitHub 链接\n")
        )
        self.assertEqual(code, 0, err)
        self.assertIn("skipped, the release has no title of its own", out)
        self.assertIn("Gitee-only appendix", out)

    def test_gitee_notes_that_were_mangled_under_the_appendix_still_fail(self) -> None:
        code, _, err = self.run_with_gitee(
            ("v2.3.3-avf.1", NOTES.replace("同步", "??") + check.GITEE_APPENDIX + "x\n")
        )
        self.assertEqual(code, 1)
        self.assertIn("Gitee notes: differs", err)

    def test_gitee_title_differs_from_the_tag_is_still_checked(self) -> None:
        code, _, err = self.run_with_gitee((TITLE.replace("同步", "??"), NOTES))
        self.assertEqual(code, 1)
        self.assertIn("Gitee title: differs", err)


if __name__ == "__main__":
    unittest.main()
