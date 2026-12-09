"""Static source checks for the cross-page branding and Persian help contract."""
from pathlib import Path
import unittest
import re
from bs4 import BeautifulSoup

ROOT = Path(__file__).resolve().parents[1]


class BrandingTests(unittest.TestCase):
    """Check real source, including standalone Auth views, without pretending to run MVC."""

    def test_growth_path_runtime_no_old_brand(self):
        """Old product name must not reappear in visible text or controller metadata."""
        for path in (ROOT / 'GrowPathService/src/main').rglob('*'):
            if path.suffix in {'.mustache', '.java', '.js', '.properties', '.css'} and path.is_file():
                self.assertIsNone(re.search(r'همراه[‌ ]رشد', path.read_text()), str(path))

    def test_auth_controls_have_persian_native_hints(self):
        """Original Auth pages keep their KYC behavior; no new public resource route is needed."""
        templates = ROOT / 'Auth/src/main/resources/templates'
        self.assertEqual(5, len(list(templates.rglob('*.mustache'))))
        for path in templates.rglob('*.mustache'):
            soup = BeautifulSoup(path.read_text(), 'html.parser')
            for control in soup.select('a[href], button, input:not([type=hidden]), video[controls]'):
                self.assertRegex(control.get('title', ''), r'[\u0600-\u06ff]', str(path))


if __name__ == '__main__':
    unittest.main()
