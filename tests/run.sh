#!/bin/sh
set -eu
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
java -m jdk.compiler/com.sun.tools.javac.Main -encoding UTF-8 -d "$out" app/src/main/java/br/dita/Typing.java app/src/main/java/br/dita/Appearance.java app/src/main/java/br/dita/StickerRules.java app/src/main/java/br/dita/TouchSpeed.java app/src/main/java/br/dita/EmojiCatalog.java tests/Checks.java tests/Icons.java
java -ea -cp "$out" br.dita.Checks
java -ea -cp "$out" br.dita.Icons
