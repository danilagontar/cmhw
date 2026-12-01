#!/bin/sh
set -eu

project_dir=$(CDPATH='' cd -- "$(dirname -- "$0")" && pwd)
mvn -q -B -f "$project_dir/pom.xml" -DskipTests package
exec java -jar "$project_dir/target/config-language-v3.jar" "$@"
