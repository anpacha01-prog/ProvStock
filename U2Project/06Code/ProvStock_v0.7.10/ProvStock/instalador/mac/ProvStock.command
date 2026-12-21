#!/bin/bash
# ProvStock v0.7.10 - MacOS. @author Andrés Pachacama, ByteWorks, @ESPE
cd "$(dirname "$0")"
if ! command -v java >/dev/null 2>&1; then
  osascript -e 'display alert "ProvStock" message "Instale Java 17 (Temurin, adoptium.net) y vuelva a abrir ProvStock."'
  exit 1
fi
java -jar ProvStock.jar
