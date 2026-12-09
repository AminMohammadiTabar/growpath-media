"""Guard the approved three-sibling layout without running a Maven build."""
import json
from pathlib import Path
import unittest
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
MODULES = ('Auth', 'DMS', 'GrowPathService')
NS = {'m': 'http://maven.apache.org/POM/4.0.0'}


class WorkspaceLayoutTests(unittest.TestCase):
    """Detect layout regressions, including case-sensitive directory names."""

    def test_exact_independent_projects(self):
        """Root is a workspace, not a fourth application or aggregator."""
        self.assertEqual('GrowPathMedia', ROOT.name)
        self.assertEqual(set(MODULES), {p.parent.name for p in ROOT.glob('*/pom.xml')})
        for obsolete in ('pom.xml', 'src', 'auth', 'dms', 'Growth-Path.code-workspace'):
            self.assertFalse((ROOT / obsolete).exists(), obsolete)
        for name in MODULES:
            with self.subTest(module=name):
                for relative in ('src/main/java', 'src/main/resources', 'src/test/java', 'README.md'):
                    self.assertTrue((ROOT / name / relative).exists(), relative)

    def test_workspace_ide_folders(self):
        """IDE uses only the three sibling projects, not overlapping roots."""
        config = json.loads((ROOT / 'GrowPathMedia.code-workspace').read_text())
        self.assertEqual([{'name': n, 'path': n} for n in MODULES], config['folders'])
        for item in config['folders']:
            self.assertTrue((ROOT / item['path'] / 'pom.xml').is_file())

    def test_maven_boundaries_and_versions(self):
        """No module depends on another module's Java artifacts; baseline is preserved."""
        poms = {n: ET.parse(ROOT / n / 'pom.xml').getroot() for n in MODULES}
        coordinates = {(p.findtext('m:groupId', namespaces=NS), p.findtext('m:artifactId', namespaces=NS)) for p in poms.values()}
        self.assertEqual(3, len(coordinates))
        for name, pom in poms.items():
            with self.subTest(module=name):
                self.assertEqual('25', pom.findtext('m:properties/m:java.version', namespaces=NS))
                self.assertEqual('4.2.0' if name == 'GrowPathService' else '4.1.2', pom.findtext('m:parent/m:version', namespaces=NS))
                self.assertIsNone(pom.find('m:modules', NS))
                for dependency in pom.findall('m:dependencies/m:dependency', NS):
                    coordinate = (dependency.findtext('m:groupId', namespaces=NS), dependency.findtext('m:artifactId', namespaces=NS))
                    self.assertNotIn(coordinate, coordinates)

    def test_shared_resources_and_local_data_ignore(self):
        """Shared QA files stay at root; local database/files remain ignored."""
        for path in ('AGENTS.md', 'docs/services.md', 'docs/project-status.md', 'tests/test_ui.py', '.agents/skills', '.claude/skills', 'GrowPathService/src/main/resources/templates', 'GrowPathService/src/main/resources/static'):
            self.assertTrue((ROOT / path).exists(), path)
        ignores = (ROOT / '.gitignore').read_text().splitlines()
        for path in ('/Auth/data/', '/Auth/logs/', '/DMS/data/', '/DMS/logs/', '/DMS/storage/', 'target/'):
            self.assertIn(path, ignores)


if __name__ == '__main__':
    unittest.main()
