package com.gringotts.domain

import com.gringotts.domain.CoinsAmount
import munit.FunSuite

class CoinsAmountTestsSuite extends FunSuite:
  test("CoinsAmount - 0 - isMeaningful"):
    val ca = CoinsAmount(0L)

    assert(!ca.isMeaningful)
    assertEquals(ca.detailed, "nothing")

  test("CoinsAmount - 0 - detailed"):
    val ca = CoinsAmount(0L)

    assertEquals(ca.detailed, "nothing")

  test("CoinsAmount - negative - isDebit"):
    val ca = CoinsAmount(-100L)

    assert(ca.isDebit)

  test("CoinsAmount - negative - detailed"):
    val ca = CoinsAmount(-100L)

    assertEquals(ca.detailed, "3 sickles 13 knuts")

  test("CoinsAmount - big positive - isDebit"):
    val ca = CoinsAmount(3248138424L)

    assert(!ca.isDebit)

  test("CoinsAmount - big positive - detailed"):
    val ca = CoinsAmount(3248138424L)

    assertEquals(ca.detailed, "6588516 galleons 1 sickles 7 knuts")

  test("CoinsAmount - various signs + sum - long result"):
    val ca1 = CoinsAmount(-300L)
    val ca2 = CoinsAmount(234L)

    assertEquals(ca1 + ca2, -66L)

  test("CoinsAmount - list - total"):
    val amounts = List(CoinsAmount(0L), CoinsAmount(-300L), CoinsAmount(234L))

    assertEquals(amounts.total, CoinsAmount(-66L))
