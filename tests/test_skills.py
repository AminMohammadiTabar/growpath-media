"""Validate the repository's development-skill package, without executing skill instructions."""

import hashlib
import json
from pathlib import Path
import re
import unittest

ROOT = Path(__file__).resolve().parents[1]
CANONICAL = ROOT / '.agents' / 'skills'
MIRROR = ROOT / '.claude' / 'skills'


def inventory(directory: Path) -> dict[str, str]:
    """Return relative paths and hashes so missing and modified support files are detected."""
    return {
        path.relative_to(directory).as_posix(): hashlib.sha256(path.read_bytes()).hexdigest()
        for path in directory.rglob('*') if path.is_file()
    }


class SkillPackageTest(unittest.TestCase):
    """Check discoverability, consistency and the project's scope guardrails."""

    @classmethod
    def setUpClass(cls):
        """Read the committed manifest once; it defines the approved skill inventory."""
        cls.manifest = json.loads((ROOT / 'docs/skills-manifest.json').read_text(encoding='utf-8'))

    def test_inventory(self):
        """Both agents must receive exactly the documented skill set."""
        expected = set(self.manifest['skills'])
        self.assertEqual(len(expected), len(self.manifest['skills']))
        for directory in (CANONICAL, MIRROR):
            with self.subTest(directory=directory.name, parent=directory.parent.name):
                self.assertEqual(expected, {p.name for p in directory.iterdir() if p.is_dir()})

    def test_skill_headers(self):
        """Every entry point needs matching name metadata and a nonempty description."""
        for name in self.manifest['skills']:
            with self.subTest(skill=name):
                body = (CANONICAL / name / 'SKILL.md').read_text(encoding='utf-8')
                parts = body.split('---', 2)
                self.assertEqual(parts[0], '')
                self.assertEqual(len(parts), 3)
                self.assertRegex(parts[1], rf'(?m)^name:\s*[\"\']?{re.escape(name)}[\"\']?\s*$')
                self.assertRegex(parts[1], r'(?m)^description:\s*\S+')
                self.assertTrue(parts[2].strip())

    def test_canonical_manifest(self):
        """Catch accidental loss or changes to copied and adapted skill files."""
        self.assertEqual(self.manifest['files'], inventory(CANONICAL))

    def test_mirror(self):
        """Prevent incompatible versions of the same skill across coding tools."""
        self.assertEqual(inventory(CANONICAL), inventory(MIRROR))

    def test_scope_and_adaptations(self):
        """Exclude the previous project's workflow and require the four adapted skills."""
        names = set(self.manifest['skills'])
        self.assertTrue({'video-kyc-development', 'quality-gate-video-kyc', 'microservices-architect'}.isdisjoint(names))
        for name in ('auth-security-mvc', 'dms-file-safety', 'http-observability', 'quality-gate-growth-path'):
            with self.subTest(skill=name):
                self.assertIn(name, names)
                text = (CANONICAL / name / 'SKILL.md').read_text(encoding='utf-8')
                self.assertIn('Growth Path', text)
                self.assertNotIn('SYSTEM-AUTH-REGISTER', text)

    def test_documentation(self):
        """Keep usage, attribution and the mandatory quality gate discoverable."""
        rules = (ROOT / 'AGENTS.md').read_text(encoding='utf-8')
        guide = (ROOT / 'docs/skills.md').read_text(encoding='utf-8')
        self.assertIn('quality-gate-growth-path', rules)
        self.assertIn('mvn clean verify', rules)
        self.assertIn('@AGENTS.md', (ROOT / 'CLAUDE.md').read_text(encoding='utf-8'))
        for name in self.manifest['skills']:
            self.assertIn(f'`{name}`', guide)
        self.assertTrue((ROOT / 'docs/skill-sources.md').is_file())


if __name__ == '__main__':
    unittest.main()
