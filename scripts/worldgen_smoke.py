"""Launch a fresh development server and assert both structures can be located."""
import pathlib
import queue
import re
import subprocess
import threading
import time

run = pathlib.Path("run")
run.mkdir(exist_ok=True)
(run / "eula.txt").write_text("eula=true\n")
(run / "server.properties").write_text(
    "level-name=bts-worldgen-smoke\nlevel-seed=192041\n"
    "generate-structures=true\nonline-mode=false\n"
    "view-distance=3\nsimulation-distance=3\n"
    "server-ip=127.0.0.1\nserver-port=25579\nspawn-protection=0\n"
)
import shutil
shutil.rmtree(run / "bts-worldgen-smoke", ignore_errors=True)
process = subprocess.Popen(
    ["gradle", "runServer", "--no-daemon", "--console=plain"],
    stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
    text=True, bufsize=1,
)
lines = queue.Queue()

def pump():
    for line in process.stdout:
        print(line, end="", flush=True)
        lines.put(line)
    lines.put(None)

threading.Thread(target=pump, daemon=True).start()

def wait_for(predicate, seconds):
    end = time.monotonic() + seconds
    while time.monotonic() < end:
        try:
            line = lines.get(timeout=min(1, max(0.01, end-time.monotonic())))
        except queue.Empty:
            continue
        if line is None:
            raise RuntimeError("Server exited before expected output")
        if predicate(line):
            return line
    raise TimeoutError("Expected server output not received")

def command(cmd):
    process.stdin.write(cmd+"\n")
    process.stdin.flush()

try:
    wait_for(lambda line: 'Done (' in line and 'For help' in line, 420)
    for name in ("abandoned_radio_station", "radio_observatory"):
        key = "beyond_the_signal:"+name
        command("execute in minecraft:overworld positioned 0 100 0 run locate structure "+key)
        result = wait_for(lambda line: (key in line and ("located at" in line or " is at [" in line))
                          or "Could not find" in line or "Unknown structure" in line
                          or "Can't find" in line or "Unable to locate" in line or "No structure" in line, 120)
        if key not in result or not ("located at" in result or " is at [" in result):
            raise RuntimeError("Locate failed: "+result)
        print("BTS LOCATE PASS: "+key, flush=True)
    command("stop")
    if process.wait(timeout=90):
        raise RuntimeError("Server exited with error")
finally:
    if process.poll() is None:
        try:
            command("stop")
            process.wait(timeout=20)
        except Exception:
            process.kill()
            process.wait()
