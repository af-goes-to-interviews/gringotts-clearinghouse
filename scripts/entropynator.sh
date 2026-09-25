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
error()   { echo -e "${RED}✖${NC}  $*" >&2; }
step()    { echo -e "\n${BOLD}${CYAN}▶ $*${NC}"; }
header()  { echo -e "\n${BOLD}══════════════════════════════════════${NC}";
            echo -e "${BOLD}  $*${NC}";
            echo -e "${BOLD}══════════════════════════════════════${NC}\n"; }
usage()   { cat <<EOF
Usage: $0 INPUT_DIR

Required options:
  INPUT_DIR    Directory containing the input files for the pipeline
EOF
          }
title()   { printf "%s_%s" "$RANDOM" "$RANDOM"
}

write()   { local line1="$1"
            local line2="$2"
            local file="$3"
            printf '%s\n' "$line1" "$line2" > "$file"
}

# ── Main ─────────────────────────────────────────────────
header "Gringotts Clearinghouse Entropynator"

if [[ $# -ne 1 ]]; then
    usage
    exit 1
fi

loc="$1"

if [[ ! -d "$loc" ]]; then
    error "Error: $loc is not a directory"
    exit 1
fi

step "Generate 10 valid input files"
for _ in {1..10}; do
    write "Credit,Debit,UDF" "1,2,3" "$loc/valid_$(title).in"
done

step "Generate 3 files with the wrong extension"
for _ in {1..3}; do
    write "Credit,Debit,UDF" "1,2,3" "$loc/$(title).mystery"
done

step "Generate 3 empty input files"
for _ in {1..3}; do
    touch "$loc/empty_$(title).in"
done

step "Generate 5 input files with unexpected fields"
write "Credit,Debit,Potato" "1,2,3" "$loc/bogus_$(title).in"
write "Credit,Potato,UDF" "1,2,3" "$loc/bogus_$(title).in"
write "Potato,Debit,UDF" "1,2,3" "$loc/bogus_$(title).in"
write "Credit,Debit,UDF,Extra" "1,2,3,4" "$loc/extra_$(title).in"
write "Credit,Debit,UDF" "1,2,3,4,5" "$loc/mismatch_$(title).in"
write "Credit,Debit" "1,2" "$loc/missing_$(title).in"

step "Generate 6 input files with wrong field data type"
write "Credit,Debit,UDF" "x,2,3" "$loc/type_$(title).in"
write "Credit,Debit,UDF" "1,x,3" "$loc/type_$(title).in"
write "Credit,Debit,UDF" "1,2,x" "$loc/type_$(title).in"

write "Credit,Debit,UDF" "1.1,2,3" "$loc/type_$(title).in"
write "Credit,Debit,UDF" "1,2.2,3" "$loc/type_$(title).in"
write "Credit,Debit,UDF" "1,2,3.3" "$loc/type_$(title).in"

step "Generate 3 input files with data in the wrong range"
write "Credit,Debit,UDF" "-1,2,3" "$loc/data_$(title).in"
write "Credit,Debit,UDF" "1,-1,3" "$loc/data_$(title).in"
write "Credit,Debit,UDF" "1,2,-1" "$loc/data_$(title).in"

step "Generate 3 input files with only one line"
for _ in {1..3}; do
    printf "Credit,Debit,UDF" > "$loc/1line_$(title).in"
done

step "Generate 3 input files with 3 lines"
for _ in {1..3}; do
    printf "%s\n" \
    "thing" \
    "another thing" \
    "yet another thing" > "$loc/3lines_$(title).in"
done

step "Generate 3 input files with non UTF-8 content"
for _ in {1..3}; do
    printf "\xC3\x28" > "$loc/evil_$(title).in"
done

success "Finished generating input files"
