#!/usr/bin/env bash
# Builds the named folders one at a time through the shared Gradle slot, printing one line each and the errors.
#   scripts/build.sh neoforge-26.3 fabric-26.3 ...
cd "$(dirname "$0")/.." || exit 1
for target in "$@"; do
    log="${TEMP:-/tmp}/bh-$target.log"
    tasks="build"
    case "$target" in fabric-*) ;; *) [ -z "$NO_SELFTEST" ] && tasks="build runGameTestServer" ;; esac
    bash /c/Users/casey/.claude/tools/gradle-slot.sh bash -c "cd $target && ./gradlew $tasks --no-daemon --console=plain" > "$log" 2>&1
    result=$(grep -E "^BUILD " "$log" | tail -1)
    test=$(grep -o "SELFTEST DONE.*" "$log" | tail -1)
    # Forge ends its test server with a non-zero code after our tests halt it; the test line is the verdict
    case "$target" in forge-*) grep -q "Execution failed for task .:runGameTestServer" "$log" && [[ $test == *"failures=0" ]] && result="BUILD SUCCESSFUL" ;; esac
    echo "== $target: ${result:-no result} $test"
    [[ $result == "BUILD SUCCESSFUL"* ]] && continue
    grep -E "error:|^e:|What went wrong" -A3 "$log" | head -${LINES_PER:-30}
done
