package com.example.data

import android.content.Context
import com.example.model.Station
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

class StationRepository(private val context: Context) {
  private val moshi: Moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()

  @Volatile private var cachedStations: List<Station>? = null

  fun loadStations(): List<Station> {
    cachedStations?.let { return it }
    val json = context.assets.open("stations.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
    val listType = Types.newParameterizedType(List::class.java, Station::class.java)
    val adapter = moshi.adapter<List<Station>>(listType)
    val loaded = adapter.fromJson(json).orEmpty()
    cachedStations = loaded
    return loaded
  }
}
