# Gringotts Clearinghouse

## Context
We have been tasked by the illustrious Gringotts Wizarding Bank to assist with their Muggle transactions. In this context, a Muggle transaction refers to a CSV file containing details from a Muggle bank that need to be translated into simple work orders for the goblins responsible for managing customers' vaults.

Historically, Gringotts has received only a handful of these transactions daily and does not anticipate any significant increase in volume. Therefore, they seek a straightforward solution that can operate efficiently on their vintage GNU/Linux laptop, ensuring that the goblins can continue to provide excellent service in managing gold for their esteemed clientele.


## Requirements
We'll be building a purely functional daily monolithic ETL pipeline that reads the files from a configurable folder, extracts and aggregates the necessary information (i.e. amount of gold and vault number), and writes them to a configurable output folder using a given template. Additionally, there should be a succinct summary of the work orders for the day.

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

How to get this thing running

## Testing 
### Unit tests 
### Data quality checks
### Performance 

## Monitoring
Where the logs lie, for now. 
Prometheus in project #3
Alerts
Outline any key metrics you are monitoring (e.g., data freshness, processing latency)

## Data delivery
The output files will be generated in the configured output folder. Each file will contain the work orders for the respective vaults, formatted according to the supplied template.

Additionally, there will be a summary file generated daily, detailing the number of vaults that need to be visited and the optimal order for processing.

### Example Output
Work Order Files: DD-MM-YYYY_vault_123.work_order
Daily Summary File: DD-MM-YYYY.summary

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
