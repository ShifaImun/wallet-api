#!/bin/sh
# Runs the tests. Testcontainers starts a temporary PostgreSQL, so Docker (or Colima) must be running.
export DOCKER_HOST="${DOCKER_HOST:-$(docker context inspect --format '{{.Endpoints.docker.Host}}')}"
export TESTCONTAINERS_DOCKER_SOCKET_OVERRIDE=/var/run/docker.sock
exec ./mvnw -ntp test "$@"
