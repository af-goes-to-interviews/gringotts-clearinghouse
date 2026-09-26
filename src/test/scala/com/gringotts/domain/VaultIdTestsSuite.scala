package com.gringotts.domain

import com.gringotts.domain.VaultId
import munit.FunSuite

class VaultIdTestsSuite extends FunSuite:
  test("VaultId - list - ordering"):
    val vaultIds = List(VaultId(123), VaultId(999), VaultId(1))

    assertEquals(vaultIds.sorted, List(VaultId(1), VaultId(123), VaultId(999)))
