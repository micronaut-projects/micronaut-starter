import unittest

from sdkman_release_tags import select_tags


class SDKMANReleaseTagsTest(unittest.TestCase):
    def test_maintenance_release_does_not_replace_newer_ga_tags(self):
        versions = [{"version": "5.2.10"}, {"version": "5.3.0"}]

        self.assertEqual(select_tags("5.2.11", versions), [])

    def test_rc_above_latest_ga_gets_latest_tag_only(self):
        versions = [{"version": "5.2.11"}, {"version": "5.3.0"}]

        self.assertEqual(select_tags("5.4.0-RC1", versions), ["latest"])

    def test_ga_below_newer_rc_gets_stable_tag_only(self):
        versions = [{"version": "5.2.11"}, {"version": "5.4.0-RC1"}]

        self.assertEqual(select_tags("5.3.0", versions), ["stable"])


if __name__ == "__main__":
    unittest.main()
