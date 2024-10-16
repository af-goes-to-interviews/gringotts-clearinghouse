# Gringotts Clearinghouse

## Context
We have been tasked by the illustrious Gringotts Wizarding Bank to assist with their Muggle transactions. In this context, a Muggle transaction refers to a CSV file containing details from a Muggle bank that need to be translated into simple work orders for the goblins responsible for managing customers' vaults.

Historically, Gringotts has received only a handful of these transactions daily and does not anticipate any significant increase in volume. Therefore, they seek a straightforward solution that can operate efficiently on their vintage GNU/Linux laptop, ensuring that the goblins can continue to provide excellent service in managing gold for their esteemed clientele.


## Requirements
We'll be building a daily monolithic ETL pipeline that reads the files from a configurable folder, extracts and aggregates the necessary information (i.e. amount of gold and vault number), and writes them to a configurable output folder using a given template. Additionally, there should be a succinct summary of the work orders for the day.

| Requirement type      | List |
|:---                   |:----|
|Functional    | The pipeline should extract gold amounts and vault numbers from the input CSV files, ensuring that there would be only one work order per vault  <br> The work orders must follow the supplied template <br> There should be exactly one summary of work orders per day, and it must include the number of vaults that need to be visited, and the optimal order |
|Non-functional| There must be a configuration file specifying the input and output folders and the template for work orders <br> The location of the configuration file should be controlled via an environment variable <br> The pipeline must be scheduled to run daily|

## Architecture & data flow
A small narrative of the choices made
Diagram here

## Tools
List the tools chosen, for which reason, and how they complement the architecture

## Setup
### Prerequisites
Before running the Gringotts Clearinghouse project, ensure you have the following installed:

- **Scala**: Version 3.5.1 or higher.
- **SBT**: Version 1.10.2 or higher.

You can verify the installations by running the following commands in your terminal:

```bash
scala -version
sbt -version
```
### Configuration file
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

TBD: How to get this thing running

## Testing 
### Unit tests 
### Data quality checks
### Performance 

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

## Monitoring
Where the logs lie, for now. 
Prometheus in project #3
Alerts
Outline any key metrics you are monitoring (e.g., data freshness, processing latency)

## Data delivery
The output files will be generated in the configured output folder. Each file will contain the work orders for the respective vaults, formatted according to the supplied template.

Additionally, there will be a summary file generated daily, detailing the number of vaults that need to be visited and the optimal order for processing.

### Example Output
- Work Order Files: DD-MM-YYYY_vault_123.work_order
- Daily Summary File: DD-MM-YYYY.summary

## Data governance
Neither input nor output files may be removed. Input files that have been successfully processed will receive a .processed extension to indicate their status.

The goblins are responsible for clearing the output folder to prevent congestion and ensure efficiency. In the event that they miss a work day, the output files will still be prefixed with the processing day for easy identification.

## Scalability
What makes the current solution scalable (if at all)
A couple "what if" scenarios + how they'd jibe with the project 
### Potential bottlenecks
x

## Security
The input and output folders must have the following permissions:

- **Input Folder**: 
  - Write access for the Muggle bank 
  - Read and write access for the pipeline
  
- **Output Folder**: 
  - Write access for the pipeline 
  - Read access for all goblins needing to access the work orders

These must be set before running the pipeline and every time the input or output folders are changed.
