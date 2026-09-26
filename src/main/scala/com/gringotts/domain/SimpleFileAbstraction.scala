package com.gringotts.domain

import com.gringotts.config.Configuration
import com.gringotts.domain.CoinsAmount.CoinsAmount
import com.gringotts.domain.VaultId.VaultId

case class SimpleFileAbstraction(name: String, content: String)

object SimpleFileAbstraction:
  private val KeyAmount = "{{amount}}"
  private val KeyVaultId = "{{vaultId}}"

  def workOrderContent(
      transactionDetails: (VaultId, CoinsAmount),
      today: String,
      config: Configuration,
  ): SimpleFileAbstraction =
    val (vaultId, amount) = transactionDetails

    SimpleFileAbstraction(
      s"${today}_vault_$vaultId.work_order.progress",
      (if amount.isDebit then config.workOrderSubtractTemplate
       else config.workOrderAddTemplate)
        .replace(KeyAmount, amount.detailed)
        .replace(KeyVaultId, vaultId.toString),
    )

  def summaryFile(vaults: Map[VaultId, CoinsAmount], today: String): SimpleFileAbstraction =
    SimpleFileAbstraction(
      s"$today.summary.progress",
      s"${vaults.size} vault(s) to visit:\n${vaults.keySet.toList.sorted.reverse.mkString("\n")}",
    )
