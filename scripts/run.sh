#!/bin/bash
set -euo pipefail

# ── Helpers ──────────────────────────────────────────────
readonly RED='\033[0;31m'
readonly BLUE='\033[0;34m'
readonly CYAN='\033[0;36m'
readonly BOLD='\033[1m'
readonly NC='\033[0m' # No Color / reset

info()    { echo -e "${BLUE}ℹ${NC}  $*"; }
error()   { echo -e "${RED}✖${NC}  $*" >&2; }
step()    { echo -e "\n${BOLD}${CYAN}▶ $*${NC}"; }
usage()   { cat <<EOF
Usage: $0 HOME_DIR

Required options:
  HOME_DIR     Home directory, contains gringotts-clearinghouse.conf, .gch-env, the JAR, logs, state
EOF
          }

# ── Main ─────────────────────────────────────────────────

if [[ $# -ne 1 ]]; then
    error "Error: exactly one argument required"
    usage
    exit 1
fi

info "Starting Gringotts-Clearinghouse run"

home_dir="$1"

if [[ ! -d "$home_dir" ]]; then
    error "Error: $1 is not a directory"
    exit 1
fi

step "Loading .gch-env from the home directory"

env_file="$home_dir/.gch-env"

if [[ ! -f "$env_file" ]]; then
    error "Error: $env_file not found. Re-run setup.sh to generate it"
    exit 1
fi

source "$env_file"

: "${JAVA_EXEC:?JAVA_EXEC missing from $env_file}"
: "${JAR_PATH:?JAR_PATH missing from $env_file}"

if [[ ! -x "$JAVA_EXEC" ]]; then
    error "Error: $JAVA_EXEC is not an executable file"
    exit 1
fi

if [[ ! -f "$JAR_PATH" ]]; then
    error "Error: $JAR_PATH not found"
    exit 1
fi

log_dir="$home_dir/logs"
job_log="$log_dir/cron_jobs.log"
exit_log="$log_dir/cron_jobs_exit_logs.log"

if [[ ! -d "$log_dir" ]]; then
    error "Error: $log_dir does not exit. Re-run setup.sh to generate it"
    exit 1
fi

step "Launching the Java process"

set +e
"$JAVA_EXEC" \
    -Dgringotts-clearinghouse.homeDir="$home_dir" \
    -classpath "$JAR_PATH" \
    com.gringotts.GringottsClearinghouse >> "$job_log" 2>&1
exit_code=$?
set -e

echo "date=$(date) exit=$exit_code" >> "$exit_log"

info "Execution completed with exit code $exit_code"

exit "$exit_code"
