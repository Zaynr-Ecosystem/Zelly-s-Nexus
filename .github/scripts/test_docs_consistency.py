# Copyright (c) 2026 Zar
#
# This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
#
# Zelly's Nexus is free software: you can redistribute it and/or modify it
# under the terms of the GNU General Public License as published by
# the Free Software Foundation, either version 3 of the License, or
# (at your option) any later version. It is distributed WITHOUT ANY
# WARRANTY. See the LICENSE file at the root of this repository.

import re
import unittest
from pathlib import Path

import yaml

REPO_ROOT = Path(__file__).resolve().parents[2]
RESOURCES = REPO_ROOT / "paper" / "src" / "main" / "resources"
JAVA_SRC = REPO_ROOT / "paper" / "src" / "main" / "java"
WIKI_DIR = REPO_ROOT.parent / "web" / "docs" / "nexus"


def wiki_text():
    return "\n".join(p.read_text(encoding="utf-8") for p in sorted(WIKI_DIR.rglob("*.md")) if not p.name.endswith(".es.md"))


PRIVATE_PERMISSIONS = {"zn.toolkit.prank", "zn.clientmod.admin"}


@unittest.skipUnless(WIKI_DIR.is_dir(), "wiki checkout not present next to the repository")

class NexusDocsConsistencyTest(unittest.TestCase):
    def test_readme_and_commands_avoid_retired_claims(self):
        for rel in ("README.md",):
            text = (REPO_ROOT / rel).read_text(encoding="utf-8")
            for banned in ("Classic Inventory GUIs", "nexus.sqlite", "use_dialogs: true", "The plugin does not declare it"):
                self.assertNotIn(banned, text, f"Stale claim {banned!r} found in {rel}")

    def test_defaults_match_docs(self):
        root_cfg = yaml.safe_load((RESOURCES / "config.yml").read_text(encoding="utf-8"))
        self.assertNotIn("register-root-aliases", (root_cfg or {}).get("commands") or {})
        auth_cfg = yaml.safe_load((RESOURCES / "modules" / "auth" / "config.yml").read_text(encoding="utf-8"))
        self.assertIs(auth_cfg["auto-login-bedrock"], True)

    def test_private_permissions_stay_out_of_the_wiki(self):
        cmds_doc = wiki_text().lower()
        for perm in sorted(PRIVATE_PERMISSIONS):
            self.assertNotIn(perm, cmds_doc, f"Private permission {perm!r} found in the wiki")

    def test_all_modules_and_declared_permissions_documented(self):
        mod_dirs = sorted(p.name for p in (RESOURCES / "modules").iterdir() if p.is_dir())
        self.assertEqual(21, len(mod_dirs))
        cmds_doc = wiki_text().lower()
        for mod in mod_dirs:
            self.assertIn(mod.lower(), cmds_doc, f"Module {mod!r} missing from the wiki")

        perms = set()
        for path in JAVA_SRC.rglob("*.java"):
            txt = path.read_text(encoding="utf-8", errors="ignore")
            for match in re.finditer(r'permission\(\s*"(zn\.[a-z0-9._-]+)"', txt):
                perms.add(match.group(1))
        for perm in sorted(perms - PRIVATE_PERMISSIONS):
            self.assertIn(perm, cmds_doc, f"Declared permission {perm!r} missing from the wiki")


if __name__ == "__main__":
    unittest.main()
