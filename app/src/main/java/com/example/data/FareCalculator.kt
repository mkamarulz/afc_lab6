package com.example.data

import com.example.model.FareQuote
import com.example.model.Station
import kotlin.math.abs
import kotlin.math.min

/**
 * Teaching-demo fare calculator for the MRT Putrajaya Line.
 * Demo fare, not official:
 * RM1.20 base + RM0.15 per station travelled (counted by list position), capped at RM6.00.
 * All money values are integer sen.
 */
object FareCalculator {
  const val BASE_FARE_SEN = 120
  const val PER_STATION_SEN = 15
  const val MAX_FARE_SEN = 600

  fun calculate(
    stations: List<Station>,
    originCode: String,
    destinationCode: String,
  ): Result<FareQuote> {
    val originIndex = stations.indexOfFirst { it.code.equals(originCode, ignoreCase = true) }
    if (originIndex < 0) {
      return Result.failure(IllegalArgumentException("Unknown origin station: $originCode"))
    }
    val destIndex = stations.indexOfFirst { it.code.equals(destinationCode, ignoreCase = true) }
    if (destIndex < 0) {
      return Result.failure(IllegalArgumentException("Unknown destination station: $destinationCode"))
    }
    if (originIndex == destIndex) {
      return Result.failure(IllegalArgumentException("Origin and destination must be different stations."))
    }

    val stationsTravelled = abs(originIndex - destIndex)
    val rawFare = BASE_FARE_SEN + (PER_STATION_SEN * stationsTravelled)
    val fareSen = min(rawFare, MAX_FARE_SEN)

    return Result.success(
      FareQuote(
        origin = stations[originIndex],
        destination = stations[destIndex],
        stationsTravelled = stationsTravelled,
        fareSen = fareSen,
        isCapped = rawFare > MAX_FARE_SEN,
      )
    )
  }

  fun calculateSen(
    stations: List<Station>,
    originCode: String,
    destinationCode: String,
  ): Result<Int> = calculate(stations, originCode, destinationCode).map { it.fareSen }
}
