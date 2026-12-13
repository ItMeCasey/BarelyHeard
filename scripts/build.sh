#!/usr/bin/env bash
# Builds the named folders one at a time through the shared Gradle slot, printing one line each and the errors.
#   scripts/build.sh neoforge-26.3 fabric-26.3 ...
cd "$(dirname "$0")/.." || exit 1
for target in "$@"; do
    log="${TEMP:-/tmp}/bh-$target.log"
    tasks="build"
    if [ -z "$NO_SELFTEST" ]; then
        case "$target" in fabric-*) tasks="build runGameTest" ;; *) tasks="build runGameTestServer" ;; esac
    fi
    java_home=$JAVA_HOME
    # the 1.20.1 Gradle and the old Fabric loader cannot read Java 25
    case "$target" in *-1.20.1|fabric-1.21.1) java_home=$(cygpath -w "$(ls -d "$HOME"/.gradle/jdks/eclipse_adoptium-21-*/jdk-21* | head -1)") ;; esac
    JAVA_HOME=$java_home bash /c/Users/casey/.claude/tools/gradle-slot.sh bash -c "cd $target && ./gradlew $tasks --no-daemon --console=plain" > "$log" 2>&1
    result=$(grep -E "^BUILD " "$log" | tail -1)
    test=$(grep -o "SELFTEST DONE.*" "$log" | tail -1)
    # Forge and Fabric end their test servers with a non-zero code after our tests halt it; the test line is the verdict
    case "$target" in forge-*|fabric-*) grep -qE "Execution failed for task .:runGameTest(Server)?." "$log" && [[ $test == *"failures=0" ]] && result="BUILD SUCCESSFUL" ;; esac
    echo "== $target: ${result:-no result} $test"
    [[ $result == "BUILD SUCCESSFUL"* ]] && continue
    grep -E "error:|^e:|What went wrong" -A3 "$log" | head -${LINES_PER:-30}
done
