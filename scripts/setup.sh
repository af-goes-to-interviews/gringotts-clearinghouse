#!/bin/bash
set -euo pipefail

# ── Helpers ──────────────────────────────────────────────
readonly RED='\033[0;31m'
readonly GREEN='\033[0;32m'
readonly BLUE='\033[0;34m'
readonly CYAN='\033[0;36m'
readonly BOLD='\033[1m'
readonly NC='\033[0m' # No Color / reset

info()    { echo -e "${BLUE}ℹ${NC}  $*"; }
success() { echo -e "${GREEN}✔${NC}  $*"; }
error()   { echo -e "${RED}✖ Error: ${NC}  $*" >&2; }
step()    { echo -e "\n${BOLD}${CYAN}▶ $*${NC}"; }
header()  { echo -e "\n${BOLD}══════════════════════════════════════${NC}";
            echo -e "${BOLD}  $*${NC}";
            echo -e "${BOLD}══════════════════════════════════════${NC}\n"; }
usage()   { cat <<EOF
Usage: $0 -j JAVA_EXEC -d HOME_DIR

Required options:
  -j JAVA_EXEC    Full absolute path to the Java executable
  -d HOME_DIR     Absolute path to the home directory, contains gringotts-clearinghouse.conf

  -h         Show this help
EOF
          }

# ── Main ─────────────────────────────────────────────────
header "Gringotts Clearinghouse Pipeline Setup"

home_dir=
java_exec=

while getopts ":j:d:h" opt; do
    case $opt in
        j)  java_exec="$OPTARG" ;;
        d)  home_dir="$OPTARG" ;;
        h)  usage; exit 0 ;;
        \?) echo "Invalid option: -$OPTARG" >&2; exit 1 ;;
        :)  echo "Option -$OPTARG requires an argument." >&2; exit 1 ;;
    esac
done

if [[ -z "$java_exec" || -z "$home_dir" ]]; then
    echo "Error: both -j and -d are required" >&2
    usage; exit 1
fi

if [ ! -d "$home_dir" ]; then
    error "Error: directory $home_dir does not exist"
    exit 1
fi

if [ ! -x "$java_exec" ]; then
    error "Error: $java_exec is not an executable file"
    exit 1
fi

step "Packaging the project"

if ! sbt clean assembly; then
  error "Error: sbt assembly failed. Aborting setup"
  exit 1
fi

if ! mkdir -p "$home_dir/logs"; then
    error "Error: could not create necessary directories"
    exit 1
fi

if ! mv target/scala-3.3.8/gringotts-clearinghouse-assembly-1.0.jar "$home_dir/gringotts-clearinghouse-1.0.jar"; then
    error "Error: moving the JAR to the home dir failed. Aborting setup."
    exit 1
fi

jar_path="$home_dir/gringotts-clearinghouse-1.0.jar"

step "Creating the .gch-env file"

env_file="$home_dir/.gch-env"

if ! cat > "$env_file" <<EOF
JAVA_EXEC="$java_exec"
JAR_PATH="$jar_path"
EOF
then
    error "Error: could not write $env_file"
    exit 1
fi

step "Adding or updating the cron job"

run_sh_path="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/run.sh"
cron_schedule="0 0 * * *" # Daily at midnight
cron_cmd="\"$run_sh_path\" \"$home_dir\""
readonly cron_marker="# gringotts_clearinghouse"
cron_job="$cron_schedule $cron_cmd $cron_marker"

if (crontab -l 2>/dev/null | grep -qF "$cron_marker"); then
  if ! (crontab -l 2>/dev/null | grep -vF "$cron_marker"; echo "$cron_job") | crontab -; then
    error "Error: could not update the cron job"
    exit 1
  else
    info "Cron job updated with: $cron_job"
  fi
else
  if ! (crontab -l 2>/dev/null; echo "$cron_job") | crontab -; then
    error "Error: could not add the cron job"
    exit 1
  else
    info "Cron job added: $cron_job"
  fi
fi

success "Finished setting up Gringotts Clearinghouse"
