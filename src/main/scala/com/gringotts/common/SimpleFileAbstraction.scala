package com.gringotts.common

case class SimpleFileAbstraction(name: String, content: String)

object SimpleFileAbstraction:
  private val KeyAmount = "{{amount}}"
  private val KeyVaultId = "{{vaultId}}"

  def workOrderContent(
      transactionDetails: (Int, BigDecimal),
      today: String,
      config: Configuration,
  ): SimpleFileAbstraction =
    val (vaultId, amount) = transactionDetails

    SimpleFileAbstraction(
      s"${today}_vault_$vaultId.work_order.progress",
      (if amount < 0 then config.workOrderSubtractTemplate
       else config.workOrderAddTemplate)
        .replace(KeyAmount, amount.abs.toString)
        .replace(KeyVaultId, vaultId.toString),
    )

  def summaryFile(
      vaultIdToAmount: Map[Int, BigDecimal],
      today: String,
  ): SimpleFileAbstraction =
    SimpleFileAbstraction(
      s"$today.summary.progress",
      s"${vaultIdToAmount.size} vault(s) to visit:\n${vaultIdToAmount.keySet.toList.sorted.reverse.mkString("\n")}",
    )
