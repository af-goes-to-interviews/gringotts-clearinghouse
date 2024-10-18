#!/bin/bash

JAR_PATH=$(pwd)"/gringotts-clearinghouse-1.0.jar" 
RUN_CMD="java -classpath $JAR_PATH com.gringotts.GringottsClearinghouse"

echo "Manually running the Gringotts Clearinghouse pipeline"
$RUN_CMD