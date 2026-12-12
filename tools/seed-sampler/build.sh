#!/bin/bash
# Builds the local seed sampler into server/mods (tools/sync-server.ps1 removes it again). Run: bash tools/seed-sampler/build.sh
cd "$(dirname "$0")/../.." || exit 1
L=server/libraries; OUT=$(mktemp -d)
CP=$(ls $L/net/neoforged/neoforge/*/neoforge-*-server.jar $L/net/neoforged/neoforge/*/neoforge-*-universal.jar $L/net/minecraft/server/*/server-*-srg.jar \
  $L/net/neoforged/bus/*/bus-*.jar $L/net/neoforged/fancymodloader/loader/*/loader-*.jar $L/com/mojang/*/*/*.jar $L/it/unimi/dsi/fastutil/*/*.jar \
  $L/org/slf4j/slf4j-api/*/*.jar server/mods/tectonic-*.jar server/mods/apollib-*.jar 2>/dev/null | tr '\n' ';')
cp -r tools/seed-sampler/src/META-INF "$OUT/"
javac -proc:none -nowarn --release 21 -cp "$CP" -d "$OUT" tools/seed-sampler/src/lbsampler/*.java || exit 1
(cd "$OUT" && jar cf out.jar META-INF lbsampler) && mv "$OUT/out.jar" server/mods/lbsampler-local.jar && rm -r "$OUT" && echo built
