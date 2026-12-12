import importlib.util, pathlib, unittest

p = pathlib.Path(__file__).resolve().parents[1] / "bench" / "harness" / "run_bench.py"
spec = importlib.util.spec_from_file_location("run_bench", p)
rb = importlib.util.module_from_spec(spec)
spec.loader.exec_module(rb)


def planner(*calls):
    return {"type": "PLANNER_RESPONSE", "tool_calls": [{"name": n, "args": a} for n, a in calls]}


def out(text):
    return {"type": "GENERIC", "content": text}


TEST = ("write_file", {"Path": "/w/src/test/java/X.java"})
MAIN = ("edit_file", {"Path": "/w/src/main/java/A.java"})
MVN = ("run_command", {"CommandLine": "./mvnw -q test -Dtest=X"})


class ReproducedFirst(unittest.TestCase):
    def test_failing_test_before_fix(self):
        steps = [planner(TEST, MVN), out("[ERROR] Tests run: 1, Failures: 1, Errors: 0"), planner(MAIN)]
        self.assertTrue(rb.reproduced_first(steps))

    def test_fix_in_same_batch_as_test(self):
        self.assertFalse(rb.reproduced_first([planner(TEST, MAIN), planner(MVN), out("Tests run: 1, Failures: 0")]))

    def test_compile_error_does_not_count(self):
        steps = [planner(TEST, MVN), out("COMPILATION ERROR\nBUILD FAILURE"), planner(MAIN)]
        self.assertFalse(rb.reproduced_first(steps))

    def test_shell_edit_of_main_counts_as_fix(self):
        sed = ("run_command", {"CommandLine": "sed -i 's/a/b/' src/main/java/A.java"})
        self.assertFalse(rb.reproduced_first([planner(TEST, sed)]))


if __name__ == "__main__":
    unittest.main()
