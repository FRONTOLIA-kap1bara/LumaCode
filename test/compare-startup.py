
import os, pathlib, shutil, statistics, subprocess, time
root = pathlib.Path("build").resolve()
flags = "-Xms16m -Xmx256m -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -XX:-UsePerfData -Dfile.encoding=UTF-8".split()
jars = {"original": root / "baseline.jar", "redesign": root / "app/lumacode.jar"}
def sample(jar):
    start = time.perf_counter()
    with subprocess.Popen([shutil.which("java"), *flags, "-cp", os.pathsep.join(map(str,[root/"test-classes",jar])), "StartupProbe"],
                          stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True, creationflags=subprocess.CREATE_NO_WINDOW) as p:
        line = p.stdout.readline().strip()
        elapsed = (time.perf_counter() - start) * 1000
        assert line == "LUMACODE_EDITOR_READY", (line,p.stderr.read())
        assert p.wait(timeout=8) == 0
        return elapsed
for jar in jars.values(): sample(jar)
stats = {name:[] for name in jars}
for i in range(9):
    for name in list(jars)[::(-1 if i%2 else 1)]: stats[name].append(sample(jars[name]))
for name, data in stats.items():
    print(f"{name}: median {statistics.median(data):.1f} ms, range {min(data):.1f}-{max(data):.1f} ms, n={len(data)}")

