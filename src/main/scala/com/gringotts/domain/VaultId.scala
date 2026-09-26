package com.gringotts.domain

object VaultId:
  opaque type VaultId = Int

  def apply(i: Int): VaultId = i

  given Ordering[VaultId] = Ordering.Int
