# Gringotts Clearinghouse

Schedule-driven file-based batch data pipeline triggered by cron, implemented in Scala 3 with Cats Effect

![Data Engineering](https://img.shields.io/badge/Data_Engineering-Pipeline-0A66C2?style=flat)
![Portfolio](https://img.shields.io/badge/Portfolio-Project%201/3-green?style=flat)
[![Maintenance](https://img.shields.io/badge/Maintained-Yes-green.svg)](https://github.com/af-goes-to-interviews/gringotts-clearinghouse)

![Scala](https://img.shields.io/badge/Scala-3-DC322F?style=flat&logo=scala&logoColor=white)
![Cron](https://img.shields.io/badge/Cron-1D1D1D?style=flat&logo=linux&logoColor=white)
![Cats Effect](https://img.shields.io/badge/Cats%20Effect-3-orange?style=flat&logo=scala&logoColor=white)
![Linux](https://img.shields.io/badge/Linux-FCC624?style=flat&logo=linux&logoColor=black)

![GitHub last commit](https://img.shields.io/github/last-commit/af-goes-to-interviews/gringotts-clearinghouse?style=flat)


## What's this? 

### Story time
We've been tasked by the Gringotts Wizarding Bank to help with their Muggle transactions! 

They have an understanding with Muggle banks - transactions will be expressed in CSVs, their Muggle currency already converted to the smallest coin (i.e. the knut), files with unique names placed directly in a directory on their old-timey GNU/Linux laptop, well before the witching hour (i.e. midnight).

What the goblins need are straightforward work orders for the day, to know what coins to take and what to put in customers' vaults, nothing fancy.

### What it does
Given file transactions from Muggle banks, it aggregates (add the credit, subtract the debit) the amount of coins per vault and generates work orders with how much needs to be added or taken out of each vault.

e.g. two transactions for vault #3, one with Credit=12313 and Debit=9, the second with Credit=989 and Debit=981031 (knuts denomination), will result into orders for the removal of 1962 galleons 16 sickles 8 knuts out of the vault, nicely formatted using a configurable template

## How it works
### High-level architecture

#### Typical ETL pipeline steps
0) config loading: the ```gringotts-clearinghouse.conf``` configuration file is loaded from the _home_ directory (received as system property _-Dgringotts-clearinghouse.homeDir_), and validated 

| Validations                                                                 |
|-----------------------------------------------------------------------------|
| 4 mandatory keys (those from the example conf); everything else is ignored  |
| the input and output directory keys must have valid directories as values   |
1) extract: move all relevant input files (regular files with ".in" extension) from the _input_ directory and any leftover _progress_ directories to the current _progress_ directory, and extract the contents into lines of text, to be passed to the next step. Of course, should a problem arise during this, it gets logged and passed on, as well. 
2) transform: take the content from the previous step and validate it; any problems get logged. The input files that could not be extracted and those that fail the validation are quarantined in the _failed_ directory. The valid content is aggregated per vault (add the credit, subtract the debit, ignore the vault if it nets to exactly zero) and transformed into work orders by applying the configured templates.

| Validations                                                                                                                                        |
|----------------------------------------------------------------------------------------------------------------------------------------------------|
| exactly 2 lines per input file                                                                                                                     |
| each line must be a CSV                                                                                                                            |
| mandatory fields are: _Credit_ (knuts added to the vault), _Debit_ (knuts taken out of the vault), _UDF_ (vault ID); others if present are ignored |
| fields must be non-negative integers, and _UDF_ cannot be zero                                                                                     |
3) load: content and names are received from the previous step. They get written to the _output_ directory, with ".progress" extension. After they're all delivered, the extension is dropped. Then the current _progress_ directory becomes the current run's _success_ directory.

```mermaid
---
title: Quick view of the data flow through the pipeline
config:
    theme: forest
---
flowchart LR
    I1@{ shape: docs, label: "**input** dir" } --> B[Read input files]
    I2@{ shape: docs, label: "possible leftover **progress** dirs" } --> B
    B --> C[Extract]  
    C --> T1["Validate"]    
    T1 --> |valid transactions| T2["Aggregate"]
    T2 --> L[Create output files]    
    L --> |write| O@{ shape: docs, label: "**output** dir
    work orders
    summary" }
```

#### Internal state

The pipeline's internal state consists of:
- PID
- date and time when execution started (local wall-clock)
- job file run marker, with ".progress" extension during the run, and ".success" when everything is completed (naming convention: _run_PID_millis.[progress|success]_)
- current _progress_ directory (naming convention: _progress_PID_millis_)
- current _success_ directory (naming convention: _success_PID_millis_)
- _failed_ directory, quarantine spot common to all runs

```mermaid
---
title: Input files flow
config:
    theme: forest
---

flowchart LR    
    I1@{ shape: docs, label: "**input** dir" } --> |move| P@{ shape: docs, label: "current **progress** dir" }
    I2@{ shape: docs, label: "possible leftover **progress** dirs" } --> |move| P 
    P --> EE>extraction error]
    EE --> |move| F@{ shape: docs, label: "**failed** dir" }
    P --> VE>validation error]
    VE --> |move| F
    P --> O>successful write to output]
    O --> |rename dir| S@{ shape: docs, label: "current **success** dir"}
```

#### Idempotency 
It's not idempotent.

The generated files have the run's date in their name. If the clerk decides that the work orders should be worded differently and updates the template in the configuration file, copies the input files from the _success_ directory back to _input_ and uses ```run.sh``` to execute the pipeline for the same day (without having cleaned the _output_ directory), then the run will end in failure because it tries to overwrite the vault and summary files. Better to fail loudly than overwrite silently. 

### Data contracts & governance
#### Upstream contracts 
The Muggle banks guarantee the unique names of the files they send, the extension of ".in", and the mandatory fields of _Credit_, _Debit_, _UDF_, presented in one CSV per file.

They agreed to send the amount converted to knuts, the lowest denomination accepted by Gringotts.

example of a valid input file named ```23420_jdfs324.in```:
```plaintext
Credit,Debit,UDF
948394,1431,99
```
#### Downstream contracts
The goblin clerk knows that it's safe to remove all files from the _output_ directory only when they see a success run marker (e.g. _run_123_90890.success_), and if they see a progress marker (e.g. _run_123_980123.progress_) to check the logs to see whether the pipeline is done or not. If the pipeline already finished, they are allowed to re-run it manually using the ```run.sh``` script ([instructions](#manually-run-the-pipeline)), or leave it to run again the next day.

They also know about the _failed_ directory which contains input files that could not be used and should be sent back to the Muggle banks for fixing.

Two types of files get produced:
1) work orders - one per vault
e.g. ```30-09-2026_vault_123.work_order``` with configurable content:
```plaintext
You need to remove 3 galleons 8 sickles 10 knuts
```
2) daily summary - one per day
e.g. ```30-09-2026.summary``` with non-configurable content (vault IDs are in reverse order because the goblins have to travel downwards from the "laptop room"):
```plaintext
2 vault(s) to visit:
3
2
```
#### Input files retention
The input files captured in state directories _success_ and _failed_ are never cleaned up by the pipeline. 

There are so few files the goblins decided they don't care about this.

### Reliability & operations
#### Failure points
Being a file-based pipeline, there are plenty of failure points easily created with a simple ```pkill -9``` or by forgetting to empty the _output_ directory after a successful run (which is a [downstream contract](#downstream-contracts)).

That's why the pipeline's internal state contains the input files it operates upon in a given run. Should it unexpectedly die at any step, there is a _progress_ or _success_ current directory to serve as a checkpoint, alongside detailed but functional logs. 

This coupled with the run file marker that's created as a first step and flipped to "success" as a last step, make way for two straightforward recovery mechanisms: 
1) if a _progress_ run file marker is detected at start and there's a corresponding (i.e. matching PID and timestamp) _success_ directory it means the failure occurred at the very last step, that the internal state and the generated files are trustworthy, so all that's needed is marking the run as successful (flipping the marker to "success" by updating its extension from ".progress" to ".success"). Then the goblin clerk can retrieve the _output_ contents and start a new run for the current day, if needed.
2) if there isn't a corresponding _success_ directory then the _output_ can't be trusted, and it's scrapped. A new run is started and it's business as usual, consuming input files from both the _input_ directory and leftover _progress_. 

#### Orchestration 
Pipeline execution is triggered by cron daily at midnight.

It can run on "demand" via the ```run.sh``` bash script ([instructions](#manually-run-the-pipeline)).

#### Observability 
Pipeline logs are stored for 30 days in ```logs/GringottsClearinghouse.log``` of the configured ```home``` directory. 

Each step notes how many files/transactions it processes and extra details that form the complete story, no surprises reserved.

<details>
<summary>
e.g. beginning sequence from GringottsClearinghouse.log, stripped of timestamps for brevity
</summary>

```plaintext
INFO  com.gringotts.config.Configurator - Loading configuration file gringotts-clearinghouse.conf from directory /tmp/gch
INFO  com.gringotts.config.Configurator - Loaded configuration file gringotts-clearinghouse.conf
INFO  com.gringotts.config.Configurator - Validated configuration file gringotts-clearinghouse.conf
INFO  c.gringotts.GringottsClearinghouse - Checking if there is a leftover progress run marker in /tmp/gch/output
INFO  c.gringotts.GringottsClearinghouse - No leftover progress run marker found in /tmp/gch/output
INFO  c.gringotts.GringottsClearinghouse - Creating run marker run_400565_1790843341716.progress
INFO  c.gringotts.GringottsClearinghouse - Run marker run_400565_1790843341716.progress created
```
</details>

<details>
<summary>
e.g. sections from GringottsClearinghouse.log logging of invalid input files
</summary>

```plaintext
...
ERROR c.g.pipeline.extract.Extractor - Failed to read file /tmp/gch/state/progress_400565_1790843341716/evil_2403_13237.in
java.nio.charset.MalformedInputException: Input length = 1
	at java.base/java.nio.charset.CoderResult.throwException(CoderResult.java:279)
	at java.base/sun.nio.cs.StreamDecoder.implRead(StreamDecoder.java:405)
...
WARN  c.g.pipeline.transform.Transformer - Validation failed for file path=/tmp/gch/state/progress_400565_1790843341716/type_6086_27652.in with problem=The value for the 'UDF' field is invalid (a positive integer was expected)
WARN  c.g.pipeline.transform.Transformer - Validation failed for file path=/tmp/gch/state/progress_400565_1790843341716/3lines_16092_26963.in with problem=The input file doesn't contain 2 rows
WARN  c.g.pipeline.transform.Transformer - Validation failed for file path=/tmp/gch/state/progress_400565_1790843341716/empty_20908_10628.in with problem=The input file doesn't contain 2 rows
WARN  c.g.pipeline.transform.Transformer - 26 input files could not be used; they will be moved to /tmp/gch/state/failed
INFO  c.g.pipeline.transform.Transformer - 26 input files have been moved to /tmp/gch/state/failed
```
</details>

<details>
<summary>
e.g. section from GringottsClearinghouse.log logging of delivering generated files
</summary>

```plaintext
2026-10-01 11:29:01 [io-compute-blocker-4] INFO  com.gringotts.pipeline.load.Loader - Starting to deliver 1 progress work orders and 1 summary into directory /tmp/gch/output
2026-10-01 11:29:01 [io-compute-blocker-4] INFO  com.gringotts.pipeline.load.Loader - Delivered the summary 01-10-2026.summary.progress
2026-10-01 11:29:01 [io-compute-blocker-4] INFO  com.gringotts.pipeline.load.Loader - Delivered the work order 01-10-2026_vault_3.work_order.progress
2026-10-01 11:29:01 [io-compute-blocker-4] INFO  com.gringotts.pipeline.load.Loader - Finished delivering 1 progress work orders and 1 summary into directory /tmp/gch/output
2026-10-01 11:29:01 [io-compute-blocker-4] INFO  com.gringotts.pipeline.load.Loader - Starting to remove the progress markers from 1 work orders and 1 summary
2026-10-01 11:29:01 [io-compute-blocker-4] INFO  com.gringotts.pipeline.load.Loader - Removed the progress markers from 1 work orders and 1 summary
2026-10-01 11:29:01 [io-compute-blocker-4] INFO  com.gringotts.pipeline.load.Loader - Starting to rename /tmp/gch/state/progress_400565_1790843341716 to /tmp/gch/state/success_400565_1790843341716
2026-10-01 11:29:01 [io-compute-blocker-4] INFO  com.gringotts.pipeline.load.Loader - Renamed /tmp/gch/state/progress_400565_1790843341716 to /tmp/gch/state/success_400565_1790843341716
```
</details>

<details>
<summary>
e.g. ending sequence from GringottsClearinghouse.log
</summary>

```plaintext
INFO  c.gringotts.GringottsClearinghouse - Updating run marker to signal success
INFO  c.gringotts.GringottsClearinghouse - Run marker successfully updated to run_400565_1790843341716.success
INFO  c.gringotts.GringottsClearinghouse - Pipeline completed successfully
```
</details>

There's also ```cron_jobs_exit_logs.log```, which stores the exit code of every cron job, alongside its timestamp.

e.g. line from ```cron_jobs_exit_logs.log```:
```plaintext
date=Thu Oct  1 11:29:01 AM EEST 2026 exit=0
```

### Constraints & design choices
#### Scalability 
Single threaded execution with in-memory aggregation and no file locking -- suitable for a low volume of transactions and the way the goblins use technology.

Of course, these aspects can easily turn into bottlenecks if the number of transactions or file size increases significantly.

#### Security  
1) The _input_, _output_, and _home_ directories must have the following permissions (must be set using ```chmod``` before running the pipeline and every time the directories are re-configured):

| op    | _input_                              | _output_               | _home_                                   |
|-------|--------------------------------------|------------------------|------------------------------------------|
| write | Muggle banks, pipeline, goblin clerk | pipeline, goblin clerk | pipeline, goblin clerk to _state/failed_ |
| read  | pipeline, goblin clerk               | pipeline, goblin clerk | pipeline, goblin clerk                   |

 
2) No secrets to handle.

## Tech stack
* backend: Scala, Bash, Cats Effect, Logback
* testing: MUnit, ScalaCheck

#### Choices
Why Cats Effect for a pipeline this small? Plain Scala would've been enough.

Mainly curiosity, effects as values was something new (to me); a different way of thinking, composing descriptions of actions rather than actual actions taking place.

## See it run
### Prerequisites
1. Required tools:
- Java: >= 17
- Scala: 3.3.8 LTS (SBT will fetch it if missing)
- SBT: 1.12.15
2. Create a _home directory_ for the pipeline. That's where everything related to its runtime will be found -- configuration file, environment paths, logs, cron exit codes, internal state, assembled JAR.

### Configuration file
The example configuration file, ```gringotts-clearinghouse.conf.example```, needs to be filled in, stripped of its ".example" suffix, and placed in the home directory mentioned above.
It must contain the following, in key-value pairs (separated by the equals sign):
- INPUT_DIR: absolute path of the directory with the input files
- OUTPUT_DIR: absolute path of the directory where the work orders and summary will be deposited
- WORK_ORDER_ADD_COINS_TEMPLATE: template for work orders conveying the addition of coins to a vault. Available variables: {{amount}} (replaced with the number of coins, formatted per denomination), and {{vaultId}} (replaced with the vault's identification number)
- WORK_ORDER_SUBTRACT_COINS_TEMPLATE: template for work orders conveying the removal of coins out from a vault. Same available variables as above.

Example:
```
INPUT_DIR=/muggle_banks/
OUTPUT_DIR=/for_goblins/
WORK_ORDER_ADD_COINS_TEMPLATE=Hello, add {{amount}} to vault {{vaultId}}
WORK_ORDER_SUBTRACT_COINS_TEMPLATE=Howdy, take {{amount}} out from vault {{vaultId}}
```

### Running the pipeline
A setup script is provided to create the necessary directories, assemble the Scala project, add the Cron entry, and safekeep details about the environment.
1. Make a note of where the Java executable is on the machine (e.g. you can run ```which java```) and save the absolute path
2. Execute the script -- run the following command in the project directory:
```bash
./scripts/setup.sh -j JAVA_EXEC -d HOME_DIR
```
where _JAVA_EXEC_ is the absolute path to the Java executable obtained in step (1) and _HOME_DIR_ is the pipeline's home directory mentioned in [Prerequisites](#Prerequisites)

e.g.
```bash
./scripts/setup.sh -j /home/human-user/.sdkman/candidates/java/current/bin/java -d /home/human-user/gringotts-clearinghouse
```

### Manually run the pipeline
Execute the script, where _HOME_DIR_ is the home directory defined above (NB: run ```setup.sh``` at least once before) -- run the following command in the project directory:
```bash
./scripts/run.sh HOME_DIR
```

### Create input files for testing purposes
A Bash script is provided to create valid and invalid input files, following known breaking points.

Execute the script, where _INPUT_DIR_ is the directory configured in the configuration file:
```bash
./scripts/entropynator.sh INPUT_DIR
```

### Simple example
For an input of 3 files:
1. 7893742_8409283.in:
```plaintext
Credit,Debit,UDF
12345,999,123
```
2. 98422342_243224.in:
```plaintext
Credit,Debit,UDF
3,873281,234
```
3. 0918_9843942924.in:
```plaintext
Credit,Debit,UDF
0,894324,234
```
3 files are generated (using the configuration provided as an example in the section [Configuration file](#configuration-file)), 2 work orders and the summary:
1. 28-09-2026_vault_123.work_order:
```plaintext
Hello, add 23 galleons 7 knuts to vault 123
```
2. 28-09-2026_vault_234.work_order:
```plaintext
Howdy, take 3585 galleons 6 sickles 23 knuts out from vault 234
```
3. 28-09-2026.summary:
```plaintext
2 vault(s) to visit:
234
123
```

### Testing
Unit tests for all pipeline steps and integration tests for beginning-to-end runs for general and recovery scenarios can be executed using:
```bash
sbt clean test
```

Coverage report can be generated using:
```bash
sbt clean coverage test coverageReport
```

## What's next?
This is the first project in a series of 3 data engineering portfolio projects.

1) this one
2) [Eldritch Stalker](https://github.com/af-goes-to-interviews/eldritch-stalker), a micro-batch IoT data pipeline orchestrated with Apache Airflow, built with Scala 3 and Apache Spark
3) [Prime Time Travelers](https://github.com/af-goes-to-interviews/prime-time-travelers), a continuous file-streaming data pipeline with a BigQuery sink, built with Scala 3 and Apache Spark