# Gringotts Clearinghouse

## Table of Contents
1. [Context](#context)
2. [Requirements](#requirements)
3. [Architecture & Data Flow](#architecture--data-flow)
4. [Tools](#tools)
5. [Setup](#setup)
   - [Prerequisites](#prerequisites)
   - [Configuration File](#configuration-file)
   - [Running the Pipeline](#running-the-pipeline)
   - [Re-running the Pipeline](#re-running-the-pipeline)
6. [Testing](#testing)
   - [Unit Tests](#unit-tests)
7. [Examples](#examples)
8. [Observability & Monitoring](#observability--monitoring)
9. [Data Delivery](#data-delivery)
10. [Data Governance](#data-governance)
11. [Scalability](#scalability)
    - [Potential Bottlenecks](#potential-bottlenecks)
12. [Security](#security)
13. [Future Improvements](#future-improvements)
14. [References](#references)


## Context
We have been tasked by the Gringotts Wizarding Bank to assist with their Muggle transactions. In this context, a Muggle transaction refers to a CSV file containing details from a Muggle bank that need to be translated into simple work orders for the goblins responsible for managing customers' vaults.

Historically, Gringotts has received only a handful of these transactions daily and does not anticipate any significant increase in volume. Therefore, they seek a straightforward solution that can operate efficiently on their vintage GNU/Linux laptop, ensuring that the goblins can continue to provide excellent service in managing gold for their esteemed clientele.


## Requirements
We'll be building a daily monolithic ETL pipeline that reads the files from a configurable folder, extracts and aggregates the necessary information (i.e. amount of gold and vault number), and writes them to a configurable output folder using a given template. Additionally, there should be a succinct summary of the work orders for the day.

| Requirement type      | List |
|:---                   |:----|
|Functional    | The pipeline should extract gold amounts and vault numbers from the input CSV files, ensuring that there would be only one work order per vault  <br> The work orders must follow the supplied templates <br> There should be exactly one summary of work orders per day, and it must include the number of vaults that need to be visited, and the optimal order |
|Non-functional| There must be a configuration file specifying the input and output folders and the templates for work orders <br> The location of the configuration file should be controlled via an environment variable <br> The pipeline must be scheduled to run daily|

## Architecture & Data Flow
The architecture of the Gringotts Clearinghouse project is designed to facilitate the efficient processing of Muggle bank transaction data. It consists of the following key components:
- Extraction: The pipeline reads transaction data from a configurable input folder. Input files are expected to have the .in extension
- Transformation:
    - Validation: Each input file must be a valid CSV, containing mandatory values for the following keys:
        - Credit (decimal)
        - Debit (decimal)
        - UDF (integer)
    - Aggregation: Financial transactions are grouped by vault ID (stored as UDF in the input CSV), summing the Credit values and subtracting the Debit values, to obtain the final amount that needs to be deposited or withdrawn from the vault
    - Formatting: Configurable templates for work orders are applied to the resulting aggregations, generating the contents of the work orders. A summary is also produced, detailing the total amount of affected vaults and the suggested order of visiting
- Loading: The work orders and summary are written to a configurable output folder

The flow diagram:
![Data flow diagram](images/data_flow_diagram.png)

## Tools
- Scala: The primary programming language used for developing the project
- Bash: The scripting language employed for the setup script
- SBT: The build tool used for managing project dependencies, compilation, and packaging
- Cats Effect: A library that enables handling I/O operations in a purely functional manner, as well as providing testing capabilities
- Log4cats: A logging library that works seamlessly with Cats Effect to provide structured logging

## Setup
### Prerequisites
Before running the Gringotts Clearinghouse project, ensure you have the following installed:

- **Java**: Version 17 or higher
- **Scala**: Version 3.3.8 LTS
- **SBT**: Version 1.12.15 or higher

You can verify the installations by running the following commands in your terminal:

```bash
java -version
scala -version
sbt -version
```

### Configuration File
It must contain the following, in key-value pairs (separated by the equals sign):
- INPUT_FOLDER, pointing to the folder with the input files (absolute path)
- OUTPUT_FOLDER, pointing to the folder where the work orders and summary will be deposited (absolute path)
- WORK_ORDER_ADD_GOLD_TEMPLATE, a piece of text to be used as a template for work orders conveying the addition of gold to a vault. Available variables: {{amount}} (replaced with the number of gold pieces), and {{vaultId}} (replaced with the vault's identification number)
- WORK_ORDER_SUBTRACT_GOLD_TEMPLATE, a piece of text to be used as a template for work orders conveying the removal of gold out from a vault. Same available variables as above.

Example:
```
INPUT_FOLDER=/muggle_banks/
OUTPUT_FOLDER=/for_goblins/
WORK_ORDER_ADD_GOLD_TEMPLATE=Hello, add {{amount}} to vault {{vaultId}}
WORK_ORDER_SUBTRACT_GOLD_TEMPLATE=Howdy, take {{amount}} out from vault {{vaultId}}
```
A sample configuration file is included in the project, named
```gringotts-clearinghouse.conf.example```

### Running the Pipeline
1. Modify ```scripts/setup.sh```if needed, to change the value of the $GRINGOTTS_CH_CONFIG_PATH environment variable. By default, it points towards $HOME/.gringotts_clearinghouse/app.conf. This means that the pipeline will expect the configuration file to be in the .gringotts_clearinghouse folder in your user home.
2. Grant execute permission to the setup script -- run the following command in the project directory:
```
chmod u+x scripts/setup.sh
```
3. Execute the script -- run the following command in the project directory:
```bash
. scripts/setup.sh
```

### Re-running the Pipeline
1. Grant execute permission to the re-run script -- run the following command in the project directory:
```
chmod u+x scripts/rerun_pipeline.sh
```
2. Execute the script -- run the following command in the project directory:
```bash
. scripts/rerun_pipeline.sh
```


## Testing
### Unit Tests
The project includes unit tests for each stage of the pipeline to ensure the correctness and reliability of the transformations.

To run the tests, execute the following in your terminal (project directory):
```bash
sbt test
```

## Examples
Given an input of three files:
- jafoiduf98742.in
```
Customer Name,Transaction ID,Description,Category,Currency,Debit,Credit,Balance,Account Number,Routing Number,Check Number,Date,Time,Merchant Name,Merchant Location,Reference Number,Memo,Exchange Rate,Fees,Tax,UDF
John Doe,1234567890,Salary Deposit,Payroll,Gold,0.00,1000.00,1000.00,987654321098,87654321,N/A,2024-10-14,10:00:00,N/A,N/A,98765432,N/A,N/A,0.00,0.00,9879
```
- jljflsaf98424.in
```
Customer Name,Transaction ID,Description,Category,Currency,Debit,Credit,Balance,Account Number,Routing Number,Check Number,Date,Time,Merchant Name,Merchant Location,Reference Number,Memo,Exchange Rate,Fees,Tax,UDF
Harry Potter,1234567891,Grocery Purchase,Food,Gold,50.00,0.00,950.00,1111222233334444,54321098,N/A,2024-10-13,12:00:00,Supermarket,City,123456,Apples,N/A,0.00,0.00,123
```
- osfs9874.in
```
Customer Name,Transaction ID,Description,Category,Currency,Debit,Credit,Balance,Account Number,Routing Number,Check Number,Date,Time,Merchant Name,Merchant Location,Reference Number,Memo,Exchange Rate,Fees,Tax,UDF
Harry Potter,1234567892,Online Shopping,Shopping,Gold,20.00,0.00,930.00,5555666677778888,67890123,N/A,2024-10-11,18:00:00,Online Store,N/A,789012,Tennis shoes,N/A,0.00,0.00,123
```

the output would be:
- 14-10-2024_vault_9879.work_order
```
Put 1000
```
- 14-10-2024_vault_123.work_order
```
Take 70
```
- 14-10-2024.summary
```
2 vaults to visit:
9879
123
```

## Observability & Monitoring
Pipeline logs are stored for 30 days at ``~/.logs/gringotts_ch``. You can modify both the log path and retention period by updating the ``logback.xml`` configuration file.

Each stage of the pipeline produces detailed logs, providing insights into its operations.

A specific area of interest is the validation phase, which is crucial in case Muggle banks send incomplete transactions. For example, you might encounter log entries like:

```
Validation failed for file path=/tmp/gringotts_clearinghouse_input1147605025412663500/broken.in with problem=The header doesn't contain the 'UDF' field!'
```

Additionally, to monitor the execution status of the pipeline, check the log file located at  ``~/.logs/gringotts_ch/cron_jobs_exit_codes.log``. This file captures the exit codes from the cron job, helping you identify any issues that arise during execution.

## Data Delivery
The output files will be generated in the configured output folder. Each file will contain the work orders for the respective vaults, formatted according to the supplied template.

Additionally, there will be a summary file generated daily, detailing the number of vaults that need to be visited and the optimal order for processing.

### Example Output
- Work Order Files: DD-MM-YYYY_vault_123.work_order
- Daily Summary File: DD-MM-YYYY.summary

## Data Governance
- **Input and output folder management**: The goblins are responsible for clearing both the input and output folders daily after they retrieve their work orders. This ensures that no stale files remain, preventing congestion and maintaining efficiency.

- **Handling pipeline failures**: If the pipeline fails, the goblins should manually clear the output folder before re-running the pipeline. This guarantees that no partial or inconsistent work orders are left behind, ensuring that a new run starts with a clean slate.

- **File naming conventions**: Output files are prefixed with the processing date for easy identification. This helps the goblins keep track of daily tasks, even if a delay or issue occurs.

## Scalability
The pipeline processes transaction files in a batch manner once per day, which works well for a moderate volume of transactions. The sequential nature of reading, transforming, and writing files is suitable for the current scale.

Data is aggregated in memory, which is manageable with small datasets.
### Potential Bottlenecks
- Memory limitations: as the number of transactions or file size increases significantly, memory usage could become a limiting factor, given that all processing is done in-memory
- File system I/O: if the number of files or the size of each file grows, disk I/O could become a bottleneck
- Single threaded execution: currently, all steps run sequentially, limiting throughput

## Security
The input and output folders must have the following permissions:

- **Input Folder**:
  - Write access for the Muggle bank
  - Read and write access for the pipeline

- **Output Folder**:
  - Write access for the pipeline
  - Read access for all goblins needing to access the work orders

These must be set before running the pipeline and every time the input or output folders are changed.

## Future Improvements
While the Gringotts Clearinghouse project is functional, there are several areas identified for future enhancement:
- [ ] Store details about failed/processed transactions into a lightweight database. This would streamline the cleaning process for the input/output folders that the goblins manage, making it easier to track which transactions have been processed or failed.
- [ ] Add tests for the validation phase using Scalacheck. Implementing these tests would enhance the robustness of the validation logic, ensuring that edge cases and potential errors are effectively handled.

## References
- "Fundamentals of Data Engineering: Plan and Build Robust Data Systems" by Joe Reis, Matt Housely
- "Grokking Functional Programming" by Michal Plachta (chapter 8)
- The README of the log4cats project: https://github.com/typelevel/log4cats
- The README of the cats-effect-testing project: https://github.com/typelevel/cats-effect-testing
