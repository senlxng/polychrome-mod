#!/bin/bash
# Installs the built Polychrome jar into Horizon instances. Usage:
#   tools/install.sh                  -> hakeroni and polychrome
#   tools/install.sh <instance> ...   -> only these
#
# NEVER plain `cp` over the jar of a running game: Java keeps the jar open and reads classes from it
# as they are first needed, so it crashes later with "ZipFile invalid LOC header". This script skips
# an instance whose game is running, and swaps the jar in with a rename (never a half-written file).
set -u
cd "$(dirname "$0")/.." || exit 1

root="${HORIZON_INSTANCES:-$HOME/Library/Application Support/horizon/instances}"
version="$(sed -n 's/^mod_version *= *//p' gradle.properties | tr -d '[:space:]')"
mc="$(sed -n 's/^minecraft_version *= *//p' gradle.properties | tr -d '[:space:]')"
jar="build/libs/polychrome-${version}+${mc}.jar"
name="$(basename "$jar")"

if [ -z "$version" ] || ! unzip -tq "$jar" >/dev/null 2>&1; then
	echo "No good jar at $jar: run ./gradlew build first"
	exit 1
fi
if [ ! -x /usr/sbin/lsof ]; then
	echo "lsof not found, can't tell if the game is running: nothing installed"
	exit 1
fi
[ $# -eq 0 ] && set -- hakeroni polychrome

failed=0
for instance in "$@"; do
	mods="$root/$instance/mods"
	if [ ! -d "$mods" ]; then
		echo "$instance: SKIPPED, no mods folder"
		failed=1
		continue
	fi
	running=0
	for old in "$mods"/polychrome-*.jar; do
		if [ -e "$old" ] && [ -n "$(/usr/sbin/lsof -t -- "$old" 2>/dev/null)" ]; then
			running=1
		fi
	done
	if [ $running -eq 1 ]; then
		echo "$instance: SKIPPED, the game is running. Close it, then run this again"
		failed=1
		continue
	fi
	tmp="$mods/.polychrome-install.tmp"
	if ! cp "$jar" "$tmp" || ! cmp -s "$jar" "$tmp" || ! mv -f "$tmp" "$mods/$name"; then
		rm -f "$tmp"
		echo "$instance: FAILED, could not write the jar"
		failed=1
		continue
	fi
	# Two Polychrome jars clash, so older versions go once the new one is in place.
	for old in "$mods"/polychrome-*.jar; do
		[ "$(basename "$old")" != "$name" ] && rm -f "$old"
	done
	echo "$instance: installed $name"
done
exit $failed
