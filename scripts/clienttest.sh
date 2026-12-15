#!/usr/bin/env bash
# Runs the in-world client test (ClientTest) on each named build, on the hidden desktop, one at a time:
#   scripts/clienttest.sh neoforge-26.3 fabric-26.3 ...
# Each build opens a fresh copy of a vanilla world of its Minecraft version (scripts/testworld.py).
repo=$(cd "$(dirname "$0")/.." && pwd)
tool=$(cygpath -m "$HOME")/.claude/tools/launch-isolated.ps1
for t in "$@"; do
    cd "$repo/$t" || continue
    rm -rf run/saves/clienttest; mkdir -p run/saves run/logs
    rm -f run/saves/clienttest/session.lock "$repo/$t/run/logs/latest.log"
    export JAVA_HOME='C:\Program Files\Microsoft\jdk-25.0.4.7-hotspot'
    case "$t" in *-1.20.1|fabric-1.21.1)
        export JAVA_HOME=$(cygpath -w "$(ls -d "$HOME"/.gradle/jdks/eclipse_adoptium-21-*/jdk-21* | head -1)") ;;
    esac
    mc=${t#*-}
    python "$(cygpath -m "$repo/scripts/testworld.py")" "$mc" "$JAVA_HOME\\bin\\java.exe" || { echo "== $t: no test world"; continue; }
    cp -r "$TEMP/bh-testworlds/$mc/world" run/saves/clienttest || { echo "== $t: no test world"; continue; }
    dir=$(cygpath -w "$repo/$t")
    powershell -NoProfile -File "$tool" -Run -WorkDir "$dir" \
        -Command "C:\\PROGRA~1\\Git\\bin\\bash.exe $(cygpath -m "$HOME")/.claude/tools/gradle-slot.sh ./gradlew runClient -I ../scripts/clienttest.init.gradle --no-daemon --console=plain" >/dev/null 2>&1
    log="$LOCALAPPDATA/launch-isolated/MCTest.log"
    result="TIMEOUT"
    for i in $(seq 1 90); do
        sleep 5
        if grep -q "CLIENTTEST DONE" "$log" 2>/dev/null; then result=$(grep -o "CLIENTTEST DONE.*" "$log"); sleep 10; break; fi
        if grep -qE "BUILD FAILED|Game crashed|Crash report saved" run/logs/latest.log "$log" 2>/dev/null; then result="CRASH"; sleep 5; break; fi
    done
    cp "$log" "${TEMP:-/tmp}/bh-clienttest-$t.log" 2>/dev/null
    powershell -NoProfile -File "$tool" -Kill -WorkDir "$dir" >/dev/null 2>&1
    # the client can outlive the launcher's kill: stop whatever Java still names this build folder
    BOOT_DIR="$dir" powershell -NoProfile -Command "Get-CimInstance Win32_Process -Filter \"Name='java.exe'\" | Where-Object { \$_.CommandLine -and (\$_.CommandLine.Replace('@@0020',' ').Replace('/','\\') -replace '\\\\\\\\+','\\').Contains(\$env:BOOT_DIR + '\\') } | ForEach-Object { taskkill /T /F /PID \$_.ProcessId }" >/dev/null 2>&1
    echo "== $t: $result"
    grep -hE "CLIENTTEST (FAIL|drew)|cannot draw the head" "${TEMP:-/tmp}/bh-clienttest-$t.log" | sed 's/^.*CLIENTTEST/CLIENTTEST/' | head -12
done
