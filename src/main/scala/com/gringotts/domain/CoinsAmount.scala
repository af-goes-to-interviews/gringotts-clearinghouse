package com.gringotts.domain

object CoinsAmount:
  opaque type CoinsAmount = Long

  def apply(l: Long): CoinsAmount = l

  extension (ca: CoinsAmount)
    def value: Long = ca
    def isMeaningful: Boolean = ca != 0
    def isDebit: Boolean = ca < 0
    def +(other: CoinsAmount): Long = ca.value + other.value
    def detailed: String =
      val allCoins = ca.value.abs
      val galleons = allCoins / 493
      val sickles = allCoins % 493 / 29
      val knuts = allCoins % 29

      val coins = List("galleons" -> galleons, "sickles" -> sickles, "knuts" -> knuts)
        .collect {
          case (coin, amount) if amount > 0 => s"$amount $coin"
        }
        .mkString(" ")

      if coins.isEmpty then "nothing" else coins
  extension (amounts: List[CoinsAmount]) def total: CoinsAmount = amounts.foldLeft(CoinsAmount(0L))(_ + _)
