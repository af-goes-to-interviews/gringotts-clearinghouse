package com.gringotts.domain

opaque type VaultId = Int

object VaultId:
  def apply(i: Int): VaultId = i

  given Ordering[VaultId] = Ordering.Int
