#!/usr/bin/env bash
# Checks Clock APKs patched with these patches, without a device.
#
# Usage:
#   scripts/check-patched-clock.sh phone PATCHED_PHONE.apk
#   scripts/check-patched-clock.sh watch PATCHED_WATCH.apk
#   scripts/check-patched-clock.sh weather PATCHED_PHONE.apk [OPENWEATHERMAP_KEY]
#   scripts/check-patched-clock.sh telemetry PATCHED_PHONE.apk
#   scripts/check-patched-clock.sh watch-telemetry PATCHED_WATCH.apk
#   scripts/check-patched-clock.sh same-key PATCHED_PHONE.apk PATCHED_WATCH.apk
#
# Needs java and the Android SDK build-tools (aapt2, dexdump, lib/apksigner.jar).
# BUILD_TOOLS defaults to the newest build-tools in ANDROID_HOME (default ~/Library/Android/sdk).
set -euo pipefail

NEW_RE='dev\.senatorhaa\.unclock'
OLD_RE='com\.google\.android\.deskclock'
SDK=${ANDROID_HOME:-$HOME/Library/Android/sdk}
BUILD_TOOLS=${BUILD_TOOLS:-$(ls -d "$SDK"/build-tools/*/ | sort -V | tail -1)}
BUILD_TOOLS=${BUILD_TOOLS%/}
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
failed=0

# expect DESCRIPTION EXPECTED ACTUAL
expect() {
  if [ "$2" = "$3" ]; then echo "ok   $1"; else echo "FAIL $1: expected $2, got $3"; failed=1; fi
}

# expect_count DESCRIPTION EXPECTED REGEX NAME: the number of lines of $work/NAME matching REGEX.
# On a mismatch it prints the matching lines (at most 5).
expect_count() {
  local actual
  actual=$(grep -cE -- "$3" "$work/$4" || true)
  if [ "$actual" = "$2" ]; then
    echo "ok   $1"
  else
    echo "FAIL $1: expected $2, got $actual"
    grep -E -- "$3" "$work/$4" | head -5 | sed 's/^[[:space:]]*/       | /' || true
    failed=1
  fi
}

apksigner() { java -jar "$BUILD_TOOLS/lib/apksigner.jar" "$@"; }

read_apk() {
  "$BUILD_TOOLS/aapt2" dump badging "$1" > "$work/badging" 2>/dev/null
  "$BUILD_TOOLS/aapt2" dump xmltree --file AndroidManifest.xml "$1" > "$work/manifest"
  "$BUILD_TOOLS/aapt2" dump resources "$1" > "$work/resources" 2>/dev/null
  mkdir -p "$work/dex"
  unzip -q -o "$1" 'classes*.dex' -d "$work/dex"
  "$BUILD_TOOLS/dexdump" -d "$work"/dex/classes*.dex > "$work/code" 2>/dev/null
}

check_common() {
  expect "signature verifies" 1 "$(apksigner verify "$1" >/dev/null 2>&1 && echo 1 || echo 0)"
  # Two watch classes look up ids with getIdentifier(name, "id", getPackageName()).
  expect_count "resource table package" 1 "^Package name=$NEW_RE " resources
  expect_count "provider authority" 1 "authorities\(0x[0-9a-f]+\)=\"$NEW_RE\.provider\"" manifest
  expect_count "old provider authorities" 0 "authorities\(0x[0-9a-f]+\)=\"$OLD_RE\." manifest
}

check_phone() {
  read_apk "$1"
  expect_count "package name and version" 1 "^package: name='$NEW_RE' versionCode='76133281'" badging
  check_common "$1"
  expect_count "original-package aliases removed" 0 'E: original-package' manifest
  expect_count "dynamic receiver permission" 2 "=\"$NEW_RE\.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION\"" manifest
  expect_count "alert broadcast permission" 1 "=\"$NEW_RE\.permission\.RECEIVE_ALERT_BROADCASTS\"" manifest
  expect_count "old permissions in manifest" 0 "=\"$OLD_RE\.(DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION|permission\.)" manifest
  expect_count "alert broadcast permission in code" 2 "const-string.*\"$NEW_RE\.permission\.RECEIVE_ALERT_BROADCASTS\"" code
  expect_count "old alert broadcast permission in code" 0 "const-string.*\"$OLD_RE\.permission\.RECEIVE_ALERT_BROADCASTS\"" code
}

check_watch() {
  read_apk "$1"
  expect_count "package name and version" 1 "^package: name='$NEW_RE' versionCode='60326770'" badging
  check_common "$1"
  expect_count "startup authority" 1 "authorities\(0x[0-9a-f]+\)=\"$NEW_RE\.androidx-startup\"" manifest
  expect_count "dynamic receiver permission" 1 "=\"$NEW_RE\.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION\"" manifest
  for pair in READ_PERMISSION:2 permission.REMOVE_ALARM:3 permission.DEBUG:2 permission.MUTATE_TIMER:5; do
    name=${pair%%:*}
    expect_count "wear permission $name" "${pair##*:}" "=\"$NEW_RE\.wear\.${name//./\\.}\"" manifest
  done
  expect_count "old permissions in manifest" 0 '="com\.google\.android\.(wearable\.)?deskclock\.([A-Z_]*PERMISSION|permission\.)' manifest
  expect_count "provider URIs in code" 3 "const-string.*\"content://$NEW_RE\.provider/" code
  expect_count "old provider URIs in code" 0 "const-string.*\"content://$OLD_RE\.provider/" code
  expect_count "Pixel Watch 2023 feature optional" 1 "^ *uses-feature-not-required: name='com\.google\.android\.feature\.PIXEL_WATCH_2023_EXPERIENCE'" badging
  expect_count "Pixel Watch feature checks in code" 0 'const-string.*"com\.google\.android\.feature\.(PIXEL_WATCH_EXPERIENCE|PIXEL_EXPERIENCE_WATCH)"' code
  # The stock app has 5 of these, the patch adds 3.
  expect_count "watch feature checks in code" 8 'const-string.*"android\.hardware\.type\.watch"' code
}

check_weather() {
  read_apk "$1"
  local ext='Ldev/senatorhaa/extension/clock/weather/'
  expect_count "weather extension merged" 1 "Class descriptor  : '${ext}WmoCodes;'" code
  expect_count "weather bridge written" 0 'WeatherBridge stub' code
  expect_count "weather hook loadWeather" 1 "invoke-static.*${ext}WeatherHooks;\.loadWeather:" code
  for hook in isWeatherAppAvailable weatherState useLegacyLoader; do
    expect_count "weather hook $hook" 1 "invoke-static.*${ext}WeatherHooks;\.$hook:" code
  done
  expect_count "coarse location permission" 1 '="android\.permission\.ACCESS_COARSE_LOCATION"' manifest
  local settings_file
  settings_file=$(grep -A1 -E ' xml/settings$' "$work/resources" | awk '/\(file\)/ {print $3; exit}')
  "$BUILD_TOOLS/aapt2" dump xmltree --file "$settings_file" "$1" > "$work/settings"
  expect_count "in-app weather switch" 1 '"unclock_open_meteo_weather"' settings
  expect_count "weather hook optInIntent" 1 "invoke-static.*${ext}WeatherHooks;\.optInIntent:" code
  expect_count "location permission activity" 1 '="dev\.senatorhaa\.extension\.clock\.weather\.LocationPermissionActivity"' manifest
  if [ -n "${2:-}" ]; then
    expect_count "OpenWeatherMap key in the bridge" 1 "const-string v0, \"$2\"" code
  fi
}

# method_headers REGEX: the dexdump header ("cls.name:sig") of each method with an instruction matching REGEX.
# REGEX goes through awk -v, which eats backslashes, so use bracket expressions instead.
method_headers() {
  LC_ALL=C awk -v re="$1" '/\|\[[0-9a-f]+\] / {h = substr($0, index($0, "] ") + 2)} h && $0 ~ re {print h; h = ""}' "$work/code"
}

# first_insns: writes "header<TAB>first instruction" for every method to $work/first.
first_insns() {
  LC_ALL=C awk '/\|\[[0-9a-f]+\] / {h = substr($0, index($0, "] ") + 2)}
    h && /\|0000: / {sub(/.*\|0000: /, ""); print h "\t" $0; h = ""}' "$work/code" > "$work/first"
}

first_insn() { LC_ALL=C awk -F'\t' -v h="$1" '$1 == h {print $2; exit}' "$work/first"; }

check_clearcut_funnel() {
  local funnel
  funnel=$(method_headers 'const-string.*"resolveComplianceData should not be invoked more than once per log[.]"')
  expect "Clearcut funnel found" 1 "$(printf '%s' "$funnel" | grep -c .)"
  expect "Clearcut funnel returns success" 1 \
    "$(first_insn "$funnel" | grep -c '^sget-object v0, Lcom/google/android/gms/common/api/Status;')"
}

# The obfuscated names change per build, so the hooked methods are found the way the patch finds them.
check_telemetry() {
  read_apk "$1"
  first_insns
  local tracker cls crash install name super caller
  check_clearcut_funnel

  tracker=$(method_headers 'const-string.*"usageReportingClient"')
  cls=${tracker%%.<init>:*}
  expect "event tracker found" 1 "$(printf '%s' "$tracker" | grep -c '[.]<init>:')"
  expect "event sink returns at once" 1 "$(LC_ALL=C awk -F'\t' -v c="$cls." '$2 == "return-void" &&
    index($1, c) == 1 && substr($1, length(c) + 1) ~ /^[^.:]+:[(]L[^;]*;[)]V$/' "$work/first" | grep -c .)"

  crash=$(method_headers 'const-string.*"failed to write counter to disk[.]"' | sed -n 1p)
  expect "Primes crash service found" 1 "$(printf '%s' "$crash" | grep -c .)"
  cls=${crash%%:*}
  cls=${cls%.*}
  install=$(method_headers 'Ljava/lang/Thread;[.]setDefaultUncaughtExceptionHandler' | grep -F "$cls." | sed -n 1p || true)
  name=${install#"$cls."}
  name=${name%%:*}
  super=$(grep -A2 -F "Class descriptor  : 'L${cls//.//};'" "$work/code" | LC_ALL=C awk -F"'" '/Superclass/ {print $2}' || true)
  # The Primes startup listener calls the crash handler install through the abstract base class.
  caller=$(method_headers "invoke-[a-z]+ [{]v[0-9]+[}], (L${cls//.//};|$super)[.]$name:[(][)]V")
  expect "Primes start found" 1 "$(printf '%s' "$caller" | grep -c .)"
  expect "Primes start returns at once" "return-void" "$(first_insn "$caller")"
}

check_watch_telemetry() {
  read_apk "$1"
  first_insns
  local logger impls dropped api calls
  check_clearcut_funnel

  # The lateinit getters of the clearcutEventLogger property return the event logger interface.
  logger=$(method_headers 'const-string.*"clearcutEventLogger"' | sed -n 's/^.*:[(][)]\(L[^;]*;\)$/\1/p' | sort -u)
  expect "event logger interface found" 1 "$(printf '%s' "$logger" | grep -c .)"
  # Classes, not interfaces, that implement it.
  impls=$(LC_ALL=C awk -v t="'$logger'" '/Class descriptor/ {c = $4; i = 0} /^  Access flags/ {itf = /INTERFACE/}
    /^  Interfaces/ {i = 1; next} /^  Static fields/ {i = 0}
    i && !itf && $3 == t {gsub(/^.L|;.$/, "", c); gsub("/", ".", c); print c}' "$work/code")
  dropped=$(printf '%s\n' "$impls" | while read -r cls; do
    [ -n "$cls" ] && LC_ALL=C awk -F'\t' -v c="$cls." '$2 == "return-void" && index($1, c) == 1 &&
      substr($1, length(c) + 1) ~ /^[^.:]+:[(]L[^;]*;[)]V$/' "$work/first" | head -1
  done | grep -c . || true)
  expect "event logger implementations found" 1 "$([ -n "$impls" ] && echo 1 || echo 0)"
  expect "every event logger drops events" "$(printf '%s' "$impls" | grep -c .)" "$dropped"

  api=$(method_headers 'const-string.*"Primes failed to initialize"')
  expect "PrimesApiImpl constructor found" 1 "$(printf '%s' "$api" | grep -c '[.]<init>:')"
  api=${api%%.<init>:*}
  calls=$(LC_ALL=C awk -F'\t' -v c="$api." 'index($1, c) == 1 && $1 !~ /[.]<(cl)?init>:/' "$work/first")
  expect "PrimesApiImpl calls found" 1 "$([ -n "$calls" ] && echo 1 || echo 0)"
  expect "every PrimesApiImpl call returns at once" 0 "$(printf '%s\n' "$calls" | grep -vc $'\treturn-void$' || true)"
  # The constructor must return before it starts the metric services.
  expect "PrimesApiImpl constructor returns before the metric services" "return-void" \
    "$(LC_ALL=C awk -v h="$api.<init>:" '/\|\[[0-9a-f]+\] / {in_m = index($0, "] " h) > 0}
      in_m && /return-void|Ljava\/util\/Set;[.]iterator/ {print ($0 ~ /return-void/ ? "return-void" : "Set.iterator"); exit}' "$work/code")"
}

same_key() {
  local phone watch
  apksigner verify --print-certs "$1" > "$work/phone-certs" 2>&1 || true
  apksigner verify --print-certs "$2" > "$work/watch-certs" 2>&1 || true
  phone=$(awk '/certificate SHA-256 digest/ {print $NF; exit}' "$work/phone-certs")
  watch=$(awk '/certificate SHA-256 digest/ {print $NF; exit}' "$work/watch-certs")
  echo "phone certificate SHA-256: $phone"
  echo "watch certificate SHA-256: $watch"
  expect "certificate found" 1 "$([ -n "$phone" ] && echo 1 || echo 0)"
  expect "same signing certificate" "$phone" "$watch"
}

case "${1:-}" in
  phone) check_phone "$2" ;;
  watch) check_watch "$2" ;;
  weather) check_weather "$2" "${3:-}" ;;
  telemetry) check_telemetry "$2" ;;
  watch-telemetry) check_watch_telemetry "$2" ;;
  same-key) same_key "$2" "$3" ;;
  *) sed -n '2,13p' "$0"; exit 2 ;;
esac
exit "$failed"
