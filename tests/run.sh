#!/bin/sh
set -eu
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
java -m jdk.compiler/com.sun.tools.javac.Main -encoding UTF-8 -d "$out" app/src/main/java/br/dita/Typing.java tests/Checks.java
java -ea -cp "$out" br.dita.Checks
