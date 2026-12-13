"""python .github/scripts/test_plan_matrix.py"""
import unittest

from plan_matrix import affected, builds, released, version_of


class PlanTest(unittest.TestCase):
    def test_all_fourteen(self):
        self.assertEqual(14, len(builds()))
        self.assertNotIn("neoforge-1.20.1", builds())

    def test_docs_build_nothing(self):
        self.assertEqual([], affected(["README.md", "docs/DESIGN.md", "branding/LISTING.md", ".github/workflows/build.yml",
                                       "PROJECT_STATUS.md", "scripts/build.sh"]))

    def test_one_loader_folder(self):
        self.assertEqual(["fabric-26.2"], affected(["fabric-26.2/build.gradle"]))

    def test_shared_folders(self):
        self.assertEqual(14, len(affected(["common/src/main/java/X.java"])))
        self.assertEqual(9, len(affected(["version-26/src/main/java/X.java"])))
        self.assertEqual(2, len(affected(["version-1.20.1/src/main/java/X.java"])))
        self.assertEqual(5, len(affected(["compat/jade-26/X.java", "compat/jade-1/X.java"])))
        self.assertEqual(4, len(affected(["compat/emi/X.java"])))

    def test_release_takes_matching_versions(self):
        version = version_of("forge-26.3")
        self.assertIn("forge-26.3", released("v" + version))
        self.assertEqual([], released("v1999.1.1"))


if __name__ == "__main__":
    unittest.main()
