#!/bin/sh
set -eu
MAVEN_VERSION=3.9.11
WRAPPER_CACHE="${MAVEN_USER_HOME:-${HOME}/.m2}/wrapper/dists/apache-maven-${MAVEN_VERSION}"
MAVEN_HOME="${WRAPPER_CACHE}/apache-maven-${MAVEN_VERSION}"
if [ ! -x "${MAVEN_HOME}/bin/mvn" ]; then
  mkdir -p "${WRAPPER_CACHE}"
  ARCHIVE="${WRAPPER_CACHE}/apache-maven-${MAVEN_VERSION}-bin.zip"
  curl -fsSL "https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/${MAVEN_VERSION}/apache-maven-${MAVEN_VERSION}-bin.zip" -o "${ARCHIVE}"
  unzip -q -o "${ARCHIVE}" -d "${WRAPPER_CACHE}"
  rm -f "${ARCHIVE}"
fi
exec "${MAVEN_HOME}/bin/mvn" "$@"
