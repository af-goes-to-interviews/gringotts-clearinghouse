#!/bin/bash

# Step 1: Set the environment variable for the Gringotts Clearinghouse configuration file
CONFIGURATION_FILE_PATH=$HOME/.gringotts_clearinghouse/app.conf

export GRINGOTTS_CH_CONFIG_PATH="$CONFIGURATION_FILE_PATH"
echo "GRINGOTTS_CH_CONFIG_PATH is set to $GRINGOTTS_CH_CONFIG_PATH"

# Step 2: Build the Scala project using sbt
echo "Packaging the Scala project..."
cd gringotts-clearinghouse

sbt assembly
if [ $? -ne 0 ]; then
  echo "Error: sbt assembly failed. Aborting setup."
  exit 1
fi

mv target/scala-3.5.1/gringotts-clearinghouse-assembly-1.0.jar ../gringotts-clearinghouse-1.0.jar

cd -

# Step 3: Set up the cron job to run the packaged JAR daily
JAR_PATH=$(pwd)"/gringotts-clearinghouse-1.0.jar" 
CRON_SCHEDULE="0 0 * * *" # Daily at midnight
CRON_CMD="GRINGOTTS_CH_CONFIG_PATH="$CONFIGURATION_FILE_PATH" java -classpath $JAR_PATH com.gringotts.GringottsClearinghouse"
CRON_OUTPUT="; echo \$? >> $HOME/.logs/gringotts_ch/cron_jobs_exit_codes.log"
CRON_JOB="$CRON_SCHEDULE $CRON_CMD $CRON_OUTPUT"

# Check if the cron job already exists
(crontab -l | grep -F "$CRON_CMD") > /dev/null 2>&1
if [ $? -eq 0 ]; then
  echo "Cron job already exists. Skipping cron setup."
else
  # Add the cron job
  (crontab -l; echo "$CRON_JOB") | crontab -
  echo "Cron job added: $CRON_JOB"
fi
