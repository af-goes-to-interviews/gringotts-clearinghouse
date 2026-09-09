package com.gringotts.common

import java.time.LocalDate
import java.time.format.DateTimeFormatter

case class SimpleFileAbstraction(name: String, content: String)

object SimpleFileAbstraction:
  private object Formatting:
    private val df = DateTimeFormatter.ofPattern("dd-MM-yyyy")

    def outputFileName(today: LocalDate, vaultId: Int) =
      s"${today.format(df)}_vault_$vaultId.work_order"

    def summaryFileName(today: LocalDate) =
      s"${today.format(df)}.summary"

    def summaryFileContent(countVaults: Int, vaultsOrder: String) =
      s"$countVaults vault(s) to visit:\n$vaultsOrder"

    val KeyAmount = "{{amount}}"
    val KeyVaultId = "{{vaultId}}"

  def workOrderContent(
      transactionDetails: (Int, BigDecimal),
      today: LocalDate,
      config: Configuration,
  ): SimpleFileAbstraction =
    val (vaultId, amount) = transactionDetails

    SimpleFileAbstraction(
      Formatting.outputFileName(today, vaultId),
      (if amount < 0 then config.workOrderSubtractTemplate
       else config.workOrderAddTemplate)
        .replace(Formatting.KeyAmount, amount.abs.toString)
        .replace(Formatting.KeyVaultId, vaultId.toString),
    )

  def summaryFile(
      vaultIdToAmount: Map[Int, BigDecimal],
      today: LocalDate,
  ): SimpleFileAbstraction =
    SimpleFileAbstraction(
      Formatting.summaryFileName(today),
      Formatting.summaryFileContent(
        vaultIdToAmount.size,
        vaultIdToAmount.keySet.toList.sorted.reverse.mkString("\n"),
      ),
    )
