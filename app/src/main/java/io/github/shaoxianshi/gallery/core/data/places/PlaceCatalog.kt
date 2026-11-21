package io.github.shaoxianshi.gallery.core.data.places

import android.content.Context
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.zip.GZIPInputStream
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class Place(
    val city: String,
    val region: String?,
    val country: String,
)

/**
 * 随包的离线城市库：`assets/places.tsv.gz`（6 列 TSV，21k 条）。
 *
 * 只做一件事：给定 GPS，找 300 km 内最近的城市。不联网、不上传坐标。
 * 生成脚本与数据来源见桌面端 `src/gallery/resources/README.md`（ODbL-1.0）。
 */
object PlaceCatalog {
    private const val MAX_DISTANCE_KM = 300.0
    private const val GRID_DEGREES = 5.0
    private const val GRID_RADIUS = 2

    @Volatile
    private var index: Index? = null

    fun nearest(context: Context, latitude: Double, longitude: Double): Place? {
        if (latitude == 0.0 && longitude == 0.0) return null
        val loaded = index ?: synchronized(this) {
            index ?: load(context)?.also { index = it }
        } ?: return null
        return loaded.nearest(latitude, longitude)
    }

    private fun load(context: Context): Index? {
        return runCatching {
            // AGP 会在打包时把 .gz 资产解压成同名去后缀文件，两种都兼容。
            val text = runCatching {
                context.assets.open("places.tsv").use { raw ->
                    BufferedReader(InputStreamReader(raw, Charsets.UTF_8)).use { it.readText() }
                }
            }.getOrElse {
                context.assets.open("places.tsv.gz").use { raw ->
                    GZIPInputStream(raw).use { gz ->
                        BufferedReader(InputStreamReader(gz, Charsets.UTF_8)).use { it.readText() }
                    }
                }
            }
            Index.parse(text)
        }.getOrNull()
    }

    private class Index(
        private val cities: List<City>,
        private val grid: Map<Long, List<Int>>,
    ) {
        fun nearest(latitude: Double, longitude: Double): Place? {
            val cellLat = floor(latitude / GRID_DEGREES).toInt()
            val cellLon = floor(longitude / GRID_DEGREES).toInt()
            var best: City? = null
            var bestDistance = Double.MAX_VALUE
            for (dLat in -GRID_RADIUS..GRID_RADIUS) {
                for (dLon in -GRID_RADIUS..GRID_RADIUS) {
                    val bucket = grid[key(cellLat + dLat, cellLon + dLon)] ?: continue
                    for (index in bucket) {
                        val city = cities[index]
                        val distance = distanceKm(latitude, longitude, city.latitude, city.longitude)
                        if (distance < bestDistance) {
                            bestDistance = distance
                            best = city
                        }
                    }
                }
            }
            val found = best ?: return null
            if (bestDistance > MAX_DISTANCE_KM) return null
            return Place(found.city, found.region, found.country)
        }

        companion object {
            fun parse(text: String): Index? {
                val cities = mutableListOf<City>()
                val grid = HashMap<Long, MutableList<Int>>()
                for (line in text.lineSequence()) {
                    if (line.isBlank() || line.startsWith("#")) continue
                    val fields = line.split('\t')
                    if (fields.size < 6) continue
                    val region = fields[0].ifBlank { null }
                    val city = fields[1]
                    val country = fields[2]
                    if (city.isBlank() || country.isBlank()) continue
                    val latitude = fields[3].toDoubleOrNull() ?: continue
                    val longitude = fields[4].toDoubleOrNull() ?: continue
                    if (latitude == 0.0 && longitude == 0.0) continue
                    val entry = City(region, city, country, latitude, longitude)
                    val index = cities.size
                    cities += entry
                    val cellLat = floor(latitude / GRID_DEGREES).toInt()
                    val cellLon = floor(longitude / GRID_DEGREES).toInt()
                    grid.getOrPut(key(cellLat, cellLon)) { mutableListOf() }.add(index)
                }
                return if (cities.isEmpty()) null else Index(cities, grid)
            }
        }
    }

    private data class City(
        val region: String?,
        val city: String,
        val country: String,
        val latitude: Double,
        val longitude: Double,
    )

    private fun key(lat: Int, lon: Int): Long = (lat.toLong() shl 32) xor (lon.toLong() and 0xffffffffL)

    private fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val earthRadius = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        return 2 * earthRadius * asin(min(1.0, sqrt(a)))
    }
}
