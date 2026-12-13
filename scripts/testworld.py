"""Makes a plain vanilla world for the in-world client test: python scripts/testworld.py <minecraft version> <java.exe>

The world goes to %TEMP%/bh-testworlds/<version>/world and is kept for the next run. A vanilla world opens without the
warning screens that a game test or modded world stops at.
"""
import glob
import os
import subprocess
import sys
import tempfile

version, java = sys.argv[1], sys.argv[2]
folder = os.path.join(tempfile.gettempdir(), "bh-testworlds", version)
done = os.path.join(folder, "world.ok")
if os.path.exists(done):
    sys.exit(0)
jar = glob.glob(os.path.expanduser(f"~/.gradle/caches/fabric-loom/{version}/minecraft-server.jar"))[0]
os.makedirs(folder, exist_ok=True)
with open(os.path.join(folder, "eula.txt"), "w") as f:
    f.write("eula=true\n")
with open(os.path.join(folder, "server.properties"), "w") as f:
    f.write("server-ip=127.0.0.1\nserver-port=8848\nonline-mode=false\nlevel-type=minecraft\\:flat\ngamemode=creative\n")
server = subprocess.Popen([java, "-jar", jar, "nogui"], cwd=folder, stdin=subprocess.PIPE, stdout=subprocess.PIPE,
                          stderr=subprocess.STDOUT, text=True, errors="replace")
ready = False
for line in server.stdout:
    if not ready and "Done (" in line:
        ready = True
        server.stdin.write("stop\n")
        server.stdin.flush()
server.wait()
if not ready:
    sys.exit(f"the {version} server never finished starting")
open(done, "w").close()
