package com.example.data

import com.example.model.CountryGeoData
import com.example.model.GeoPoint
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.tan

/**
 * Simplified realistic geographic coastline polygons (lon/lat degrees) for 40 playable sovereign
 * nations plus non-playable reference landmasses (Greenland, Central America, minor context).
 * Projected via Miller cylindrical projection for clean global legibility on phone and tablet.
 */
object WorldMapPolygons {

    // Normalized map world coordinates: x in [0, 1], y in [0, 1]
    // Latitude clamped to [-58, +80] to give continents generous visual prominence.
    private const val MIN_LAT = -58.0
    private const val MAX_LAT = 80.0

    private fun millerYRaw(latDeg: Double): Double {
        val rad = latDeg * PI / 180.0
        return 1.25 * ln(tan(PI / 4.0 + 0.4 * rad))
    }

    private val MAX_MILLER = millerYRaw(MAX_LAT)
    private val MIN_MILLER = millerYRaw(MIN_LAT)

    fun projectLonLat(lon: Float, lat: Float): Pair<Float, Float> {
        val clampedLat = lat.toDouble().coerceIn(MIN_LAT, MAX_LAT)
        val x = ((lon + 180f) / 360f).coerceIn(0f, 1f)
        val yRaw = millerYRaw(clampedLat)
        val y = ((MAX_MILLER - yRaw) / (MAX_MILLER - MIN_MILLER)).toFloat().coerceIn(0f, 1f)
        return x to y
    }

    fun unprojectXY(x: Float, y: Float): GeoPoint {
        val lon = x * 360f - 180f
        val yRaw = MAX_MILLER - y.toDouble() * (MAX_MILLER - MIN_MILLER)
        val rad = (kotlin.math.atan(kotlin.math.exp(yRaw / 1.25)) - PI / 4.0) / 0.4
        val lat = (rad * 180.0 / PI).toFloat()
        return GeoPoint(lon, lat)
    }

    private fun pts(vararg coords: Float): List<GeoPoint> {
        val list = ArrayList<GeoPoint>(coords.size / 2)
        var i = 0
        while (i + 1 < coords.size) {
            list.add(GeoPoint(coords[i], coords[i + 1]))
            i += 2
        }
        return list
    }

    // Non-playable decorative reference landmasses so world geography reads unmistakably as Earth
    val contextLandmasses: List<List<GeoPoint>> = listOf(
        // Greenland
        pts(
            -44f, 60f, -52f, 63f, -55f, 68f, -68f, 76f, -52f, 80f, -20f, 80f,
            -18f, 74f, -24f, 68f, -35f, 64f, -44f, 60f
        ),
        // Central America isthmus
        pts(
            -92f, 15f, -88f, 16f, -83f, 15f, -83f, 10f, -79f, 8f, -78f, 9f,
            -81f, 8f, -85f, 10f, -89f, 13f, -92f, 15f
        ),
        // Iceland
        pts(-24f, 64f, -22f, 66f, -15f, 66.5f, -14f, 64.5f, -20f, 63.5f, -24f, 64f),
        // Madagascar
        pts(44f, -25f, 47f, -25f, 50f, -15f, 49f, -12f, 44f, -16f, 44f, -25f),
        // Norway/Finland outline context
        pts(5f, 60f, 10f, 64f, 19f, 69f, 30f, 70f, 30f, 60f, 22f, 60f, 18f, 66f, 12f, 60f, 5f, 60f),
        // Central Asia filler (Kazakhstan/Mongolia/etc.)
        pts(
            52f, 45f, 60f, 51f, 73f, 54f, 87f, 49f, 96f, 49f, 118f, 47f,
            106f, 42f, 88f, 43f, 74f, 40f, 62f, 36f, 53f, 40f, 52f, 45f
        ),
        // Sahara/Sahel/Horn Africa context
        pts(
            -17f, 21f, -12f, 28f, -5f, 28f, 9f, 33f, 25f, 32f, 32f, 22f,
            40f, 15f, 49f, 11f, 41f, -2f, 33f, -10f, 25f, -10f, 14f, -17f,
            12f, -5f, 8f, 4f, -3f, 5f, -13f, 10f, -17f, 21f
        ),
        // Mainland SE Asia (Myanmar/Thailand/Vietnam/Malaysia)
        pts(
            93f, 22f, 100f, 21f, 105f, 22f, 109f, 17f, 109f, 12f, 104f, 10f,
            101f, 13f, 100f, 6f, 103f, 2f, 101f, 1f, 98f, 8f, 97f, 16f, 93f, 22f
        ),
        // Philippines
        pts(120f, 18f, 122f, 17f, 124f, 13f, 126f, 7f, 123f, 7f, 120f, 14f, 120f, 18f),
        // Bolivia / Paraguay / Uruguay / Ecuador filler
        pts(-70f, -10f, -60f, -12f, -57f, -20f, -60f, -25f, -65f, -22f, -69f, -17f, -70f, -10f),
        pts(-58f, -30f, -53f, -33f, -56f, -35f, -59f, -34f, -58f, -30f),
        pts(-81f, 1f, -75f, 0f, -76f, -4f, -80f, -4f, -81f, 1f),
        // Sri Lanka
        pts(79.5f, 9.5f, 81.5f, 8f, 81f, 6f, 79.8f, 6.5f, 79.5f, 9.5f),
        // Papua New Guinea
        pts(141f, -3f, 148f, -6f, 150f, -10f, 143f, -9f, 141f, -3f),
        // Antarctica slim rim
        pts(-180f, -57.5f, -60f, -56f, 0f, -57f, 90f, -57f, 180f, -57.5f, 180f, -58f, -180f, -58f, -180f, -57.5f)
    )

    // 40 playable countries with recognizable coastlines
    val countriesGeo: Map<String, CountryGeoData> = listOf(
        // ---- NORTH AMERICA (3) ----
        CountryGeoData(
            id = "CAN",
            center = GeoPoint(-106f, 56f),
            polygons = listOf(
                pts(
                    -141f, 69f, -126f, 70f, -110f, 70f, -95f, 69f, -83f, 66f, -78f, 62f,
                    -66f, 60f, -56f, 53f, -61f, 46f, -67f, 45f, -71f, 45f, -76f, 44f,
                    -83f, 42f, -90f, 47f, -95f, 49f, -112f, 49f, -123f, 49f, -127f, 51f,
                    -130f, 55f, -138f, 59f, -141f, 60f, -141f, 69f
                ),
                // Baffin Island
                pts(-86f, 71f, -73f, 73f, -63f, 66f, -68f, 63f, -82f, 67f, -86f, 71f)
            )
        ),
        CountryGeoData(
            id = "USA",
            center = GeoPoint(-98f, 39f),
            polygons = listOf(
                // Lower 48
                pts(
                    -124.7f, 48.3f, -123f, 49f, -95f, 49f, -90f, 47f, -83f, 42.5f, -76f, 44f,
                    -71f, 45f, -67f, 44.5f, -70f, 41.5f, -74f, 40.5f, -76f, 36.5f, -81f, 31f,
                    -80.2f, 25.2f, -82f, 26f, -83f, 29f, -89f, 29.2f, -94f, 29.5f, -97.2f, 26f,
                    -100f, 28f, -104f, 29.5f, -106.5f, 31.8f, -111f, 31.3f, -117.1f, 32.5f,
                    -120.5f, 34.5f, -122.5f, 37.8f, -124.4f, 42f, -124.7f, 48.3f
                ),
                // Alaska
                pts(
                    -141f, 69.5f, -156f, 71f, -166f, 68f, -164f, 63f, -166f, 60f,
                    -160f, 55.5f, -152f, 58f, -145f, 60f, -138f, 59f, -141f, 60f, -141f, 69.5f
                )
            )
        ),
        CountryGeoData(
            id = "MEX",
            center = GeoPoint(-102f, 23f),
            polygons = listOf(
                pts(
                    -117.1f, 32.5f, -111f, 31.3f, -106.5f, 31.8f, -103f, 29f, -97.2f, 26f,
                    -97.5f, 21f, -94f, 18.2f, -90.5f, 21.3f, -87f, 21f, -88.5f, 18f,
                    -92f, 15f, -96f, 16f, -102f, 18f, -105.5f, 20.5f, -109f, 25f,
                    -112.5f, 29.5f, -114.5f, 31f, -113f, 26f, -110f, 23f, -112f, 24.5f,
                    -115.5f, 28.5f, -117.1f, 32.5f
                )
            )
        ),

        // ---- LATIN AMERICA (7) ----
        CountryGeoData(
            id = "CUB",
            center = GeoPoint(-79f, 21.8f),
            tapRadiusDeg = 5.5f,
            polygons = listOf(
                pts(-84.9f, 21.8f, -82f, 23.1f, -77.5f, 21.9f, -74.2f, 20.2f, -77f, 19.9f, -81f, 21.8f, -84.9f, 21.8f)
            )
        ),
        CountryGeoData(
            id = "VEN",
            center = GeoPoint(-66f, 7f),
            polygons = listOf(
                pts(
                    -73f, 11f, -69f, 12f, -62f, 10.5f, -59.8f, 8.5f, -60.5f, 5f,
                    -65f, 1.5f, -67.5f, 2f, -68f, 6.5f, -72.5f, 7.5f, -73f, 11f
                )
            )
        ),
        CountryGeoData(
            id = "COL",
            center = GeoPoint(-73.5f, 4f),
            polygons = listOf(
                pts(
                    -79f, 8.5f, -75.5f, 11f, -71.5f, 12f, -72.5f, 7.5f, -68f, 6.5f,
                    -67.5f, 2f, -70f, -4f, -75f, 0f, -78.8f, 1.5f, -77.5f, 6f, -79f, 8.5f
                )
            )
        ),
        CountryGeoData(
            id = "PER",
            center = GeoPoint(-75f, -10f),
            polygons = listOf(
                pts(
                    -81.2f, -4.5f, -75f, 0f, -70f, -4f, -69f, -11f, -69f, -17f,
                    -70.5f, -18.3f, -76f, -14f, -78.5f, -9f, -81.2f, -4.5f
                )
            )
        ),
        CountryGeoData(
            id = "BRA",
            center = GeoPoint(-52f, -12f),
            polygons = listOf(
                pts(
                    -70f, -4f, -67.5f, 2f, -60.5f, 5f, -51f, 3.5f, -48.5f, 0f,
                    -41f, -2.8f, -34.8f, -7f, -38.5f, -13f, -40.5f, -21f, -43.5f, -23f,
                    -48.5f, -26f, -52.5f, -33.5f, -56f, -30f, -57.5f, -22f, -58f, -18f,
                    -62f, -13f, -69f, -11f, -73.8f, -7.5f, -70f, -4f
                )
            )
        ),
        CountryGeoData(
            id = "CHL",
            center = GeoPoint(-71f, -36f),
            polygons = listOf(
                pts(
                    -70.5f, -18.3f, -68.5f, -22f, -70f, -30f, -70.2f, -38f, -71.5f, -46f,
                    -73f, -55f, -75.5f, -51f, -74.5f, -44f, -73.5f, -37f, -71.5f, -30f,
                    -70.8f, -23f, -70.5f, -18.3f
                )
            )
        ),
        CountryGeoData(
            id = "ARG",
            center = GeoPoint(-64f, -35f),
            polygons = listOf(
                pts(
                    -68f, -22f, -62f, -22f, -54f, -26f, -57f, -30f, -58.5f, -35f,
                    -57.5f, -38f, -62f, -41f, -65f, -46f, -68f, -52f, -67f, -55f,
                    -72.5f, -54f, -71.5f, -46f, -70.2f, -38f, -70f, -30f, -68f, -22f
                )
            )
        ),

        // ---- EUROPE (10) ----
        CountryGeoData(
            id = "GBR",
            center = GeoPoint(-2.5f, 54f),
            tapRadiusDeg = 5.0f,
            polygons = listOf(
                pts(-5.5f, 50.1f, 1.8f, 51.1f, 1.5f, 52.8f, -1.5f, 55.6f, -2.2f, 57.6f, -5.2f, 58.6f, -6f, 55.5f, -4.5f, 53.5f, -5.5f, 50.1f),
                pts(-8.2f, 54.4f, -5.6f, 54.8f, -6.2f, 52.1f, -9.8f, 52f, -8.2f, 54.4f)
            )
        ),
        CountryGeoData(
            id = "ESP",
            center = GeoPoint(-3.5f, 40f),
            polygons = listOf(
                pts(
                    -9.2f, 42.9f, -1.8f, 43.4f, 3.2f, 42.4f, 0.5f, 39f, -2f, 36.8f,
                    -5.6f, 36f, -7.4f, 37.1f, -7.4f, 41.8f, -9.2f, 42.9f
                )
            )
        ),
        CountryGeoData(
            id = "FRA",
            center = GeoPoint(2.5f, 46.5f),
            polygons = listOf(
                pts(
                    -4.5f, 48.5f, 2.5f, 51f, 6.2f, 49.5f, 7.8f, 48f, 6.8f, 45.8f,
                    7.4f, 43.7f, 3.2f, 42.4f, -1.8f, 43.4f, -1.5f, 46f, -4.5f, 48.5f
                )
            )
        ),
        CountryGeoData(
            id = "DEU",
            center = GeoPoint(10.5f, 51f),
            polygons = listOf(
                pts(
                    6.2f, 49.5f, 6.8f, 53.4f, 8.8f, 54.9f, 14.3f, 53.9f,
                    14.8f, 51f, 12.2f, 48.5f, 13.5f, 47.5f, 7.8f, 47.6f, 6.2f, 49.5f
                )
            )
        ),
        CountryGeoData(
            id = "ITA",
            center = GeoPoint(12.5f, 42.5f),
            polygons = listOf(
                pts(
                    7f, 45.8f, 12.2f, 46.5f, 13.8f, 45.6f, 14.5f, 42.5f, 18.4f, 40.2f,
                    16.1f, 38f, 15.2f, 39.2f, 12.3f, 41.8f, 9.2f, 44.3f, 7f, 45.8f
                ),
                // Sicily
                pts(12.5f, 38f, 15.6f, 38.2f, 15.1f, 36.7f, 12.6f, 37.5f, 12.5f, 38f)
            )
        ),
        CountryGeoData(
            id = "POL",
            center = GeoPoint(19.2f, 52f),
            polygons = listOf(
                pts(
                    14.3f, 53.9f, 19.6f, 54.4f, 23.6f, 54.1f, 24.1f, 51.2f,
                    22.5f, 49f, 18.8f, 49.5f, 14.8f, 51f, 14.3f, 53.9f
                )
            )
        ),
        CountryGeoData(
            id = "SWE",
            center = GeoPoint(16.5f, 62.5f),
            polygons = listOf(
                pts(
                    11.2f, 58.9f, 13f, 62f, 17f, 66.5f, 21f, 69f, 24f, 66f,
                    20f, 63f, 18.5f, 59.3f, 15.8f, 56.2f, 12.8f, 55.6f, 11.2f, 58.9f
                )
            )
        ),
        CountryGeoData(
            id = "GRC",
            center = GeoPoint(22f, 39f),
            tapRadiusDeg = 4.5f,
            polygons = listOf(
                pts(19.6f, 39.8f, 26.2f, 41.3f, 25f, 40f, 23.5f, 37.8f, 21.8f, 36.8f, 19.8f, 38.6f, 19.6f, 39.8f)
            )
        ),
        CountryGeoData(
            id = "UKR",
            center = GeoPoint(31.5f, 49f),
            polygons = listOf(
                pts(
                    22.5f, 49f, 24.1f, 51.2f, 31f, 52.1f, 35.5f, 51.2f, 40f, 49.2f,
                    38.2f, 47f, 34f, 45.2f, 30f, 46f, 26.5f, 48.2f, 22.5f, 49f
                )
            )
        ),
        CountryGeoData(
            id = "RUS",
            center = GeoPoint(88f, 62f),
            polygons = listOf(
                pts(
                    28f, 60f, 31f, 69f, 44f, 68f, 58f, 70f, 72f, 73f, 102f, 75f,
                    126f, 73f, 150f, 70f, 175f, 66f, 171f, 60f, 160f, 53f, 156f, 59f,
                    142f, 55f, 136f, 44f, 131f, 43f, 127f, 53f, 118f, 47f, 96f, 49f,
                    87f, 49f, 73f, 54f, 60f, 51f, 50f, 48f, 47f, 43f, 40f, 44f,
                    38.2f, 47f, 40f, 49.2f, 35.5f, 51.2f, 31f, 52.1f, 28f, 56f, 28f, 60f
                )
            )
        ),

        // ---- MIDDLE EAST (6) ----
        CountryGeoData(
            id = "TUR",
            center = GeoPoint(35f, 39f),
            polygons = listOf(
                pts(
                    26.2f, 41.3f, 31f, 41.6f, 36.5f, 41.4f, 41.5f, 41.5f, 44.5f, 39.5f,
                    43.5f, 37f, 36.5f, 36.5f, 30.5f, 36.3f, 26.2f, 38.5f, 26.2f, 41.3f
                )
            )
        ),
        CountryGeoData(
            id = "ISR",
            center = GeoPoint(35f, 31.5f),
            tapRadiusDeg = 5.0f,
            polygons = listOf(
                pts(34.3f, 31.3f, 35.2f, 33.1f, 35.8f, 32.8f, 35.3f, 30.5f, 34.9f, 29.5f, 34.3f, 31.3f)
            )
        ),
        CountryGeoData(
            id = "EGY",
            center = GeoPoint(30f, 27f),
            polygons = listOf(
                pts(
                    25f, 31.6f, 32.5f, 31.5f, 34.8f, 29.5f, 36.5f, 22f, 25f, 22f, 25f, 31.6f
                )
            )
        ),
        CountryGeoData(
            id = "SAU",
            center = GeoPoint(45f, 24f),
            polygons = listOf(
                pts(
                    34.9f, 29.5f, 39f, 32f, 45f, 30f, 48.2f, 29f, 51.3f, 24.5f,
                    55.5f, 22f, 52.5f, 18.5f, 44f, 17f, 42.5f, 16.5f, 39f, 21.5f, 34.9f, 29.5f
                )
            )
        ),
        CountryGeoData(
            id = "ARE",
            center = GeoPoint(54.3f, 24.1f),
            tapRadiusDeg = 5.2f,
            polygons = listOf(
                pts(51.5f, 24.4f, 53.8f, 24.6f, 56.3f, 26f, 56f, 24f, 54.8f, 22.8f, 51.5f, 23.2f, 51.5f, 24.4f)
            )
        ),
        CountryGeoData(
            id = "IRN",
            center = GeoPoint(53f, 32.5f),
            polygons = listOf(
                pts(
                    44.5f, 39.5f, 48.5f, 38.5f, 54f, 37.5f, 60.8f, 36.5f, 63f, 31f,
                    61.5f, 25.2f, 56.5f, 26.2f, 52f, 27.8f, 48.5f, 30f, 45.5f, 33.5f,
                    44f, 36.8f, 44.5f, 39.5f
                )
            )
        ),

        // ---- AFRICA (5) ----
        CountryGeoData(
            id = "MAR",
            center = GeoPoint(-6.5f, 31.8f),
            polygons = listOf(
                pts(-9.5f, 30f, -6f, 34f, -1.8f, 35.1f, -2.5f, 32f, -5.5f, 29.5f, -12.5f, 27f, -9.5f, 30f)
            )
        ),
        CountryGeoData(
            id = "NGA",
            center = GeoPoint(8f, 9f),
            polygons = listOf(
                pts(3f, 13.5f, 13.5f, 13.8f, 14.2f, 11f, 11.5f, 6.5f, 8.5f, 4.5f, 4.5f, 5.5f, 2.8f, 6.5f, 3f, 13.5f)
            )
        ),
        CountryGeoData(
            id = "COD",
            center = GeoPoint(23.5f, -3f),
            polygons = listOf(
                pts(18f, 4.5f, 27f, 5f, 30.8f, 2f, 29.5f, -8f, 29.5f, -13f, 23f, -11f, 17f, -8f, 12.2f, -6f, 15.5f, -3f, 18f, 4.5f)
            )
        ),
        CountryGeoData(
            id = "KEN",
            center = GeoPoint(38f, 0.5f),
            polygons = listOf(
                pts(34.2f, 4.5f, 41.5f, 3.8f, 41.5f, -1.6f, 39.2f, -4.6f, 34.2f, -1f, 34.2f, 4.5f)
            )
        ),
        CountryGeoData(
            id = "ZAF",
            center = GeoPoint(24f, -29f),
            polygons = listOf(
                pts(
                    16.5f, -28.6f, 20f, -24.7f, 26f, -24f, 31f, -22.2f, 32.8f, -26.8f,
                    31f, -30f, 25.5f, -34f, 18.4f, -34.4f, 17.5f, -31.5f, 16.5f, -28.6f
                )
            )
        ),

        // ---- ASIA-PACIFIC (7) ----
        CountryGeoData(
            id = "PAK",
            center = GeoPoint(69f, 30f),
            polygons = listOf(
                pts(
                    61.5f, 25.2f, 63f, 31f, 67f, 33f, 71f, 36.5f, 75f, 36.5f,
                    75.5f, 32.5f, 71f, 27.5f, 67.5f, 24.8f, 61.5f, 25.2f
                )
            )
        ),
        CountryGeoData(
            id = "IND",
            center = GeoPoint(78.5f, 22f),
            polygons = listOf(
                pts(
                    68.2f, 23.6f, 71f, 27.5f, 75.5f, 32.5f, 78f, 34.5f, 80.5f, 30f,
                    88f, 27.5f, 94f, 28f, 96.5f, 27f, 93f, 22f, 88.5f, 22f,
                    85f, 19.5f, 80.3f, 13f, 77.5f, 8.1f, 74f, 15f, 72.5f, 20.5f, 68.2f, 23.6f
                )
            )
        ),
        CountryGeoData(
            id = "CHN",
            center = GeoPoint(104f, 35f),
            polygons = listOf(
                pts(
                    74f, 40f, 88f, 43f, 106f, 42f, 118f, 47f, 127f, 53f, 134.5f, 48.2f,
                    131f, 43f, 124f, 40f, 121.5f, 37.5f, 122f, 31.5f, 120.5f, 27f,
                    114f, 22.3f, 108f, 21.5f, 100f, 21f, 97f, 28f, 88f, 27.5f,
                    80.5f, 30f, 75f, 35f, 74f, 40f
                )
            )
        ),
        CountryGeoData(
            id = "KOR",
            center = GeoPoint(127.8f, 36.2f),
            tapRadiusDeg = 4.8f,
            polygons = listOf(
                pts(126.1f, 37.8f, 128.4f, 38.6f, 129.5f, 35.1f, 126.5f, 34.4f, 126.1f, 37.8f)
            )
        ),
        CountryGeoData(
            id = "TWN",
            center = GeoPoint(121f, 23.7f),
            tapRadiusDeg = 5.0f,
            polygons = listOf(
                pts(120.2f, 25f, 121.9f, 25.2f, 121.6f, 22.8f, 120.7f, 21.9f, 120f, 23.5f, 120.2f, 25f)
            )
        ),
        CountryGeoData(
            id = "JPN",
            center = GeoPoint(138.5f, 36.5f),
            tapRadiusDeg = 5.0f,
            polygons = listOf(
                // Honshu + Kyushu
                pts(130f, 31.5f, 132f, 33.8f, 136f, 34.3f, 140.5f, 35.6f, 141.5f, 39.5f, 140.5f, 41.3f, 139f, 37.8f, 135f, 35.5f, 131f, 34.2f, 130f, 31.5f),
                // Hokkaido
                pts(140.2f, 42f, 145.5f, 43.3f, 144.2f, 44.5f, 141.5f, 45.3f, 140.2f, 42f)
            )
        ),
        CountryGeoData(
            id = "IDN",
            center = GeoPoint(114f, -2f),
            polygons = listOf(
                // Sumatra
                pts(95.5f, 5.5f, 99f, 3f, 104.5f, -3f, 105.5f, -5.8f, 102f, -4f, 97f, 1f, 95.5f, 5.5f),
                // Java
                pts(105.8f, -6.2f, 114.5f, -8.3f, 114f, -8.8f, 105.8f, -6.8f, 105.8f, -6.2f),
                // Borneo (Kalimantan)
                pts(109f, 1.5f, 117.5f, 3.8f, 119f, -1f, 115f, -3.5f, 110.5f, -2.5f, 109f, 1.5f),
                // Sulawesi
                pts(119f, -0.5f, 125f, 1.4f, 122.5f, -4.5f, 119f, -5f, 119f, -0.5f),
                // Western Papua
                pts(131f, -1f, 141f, -2.6f, 141f, -8.5f, 135f, -4.5f, 131f, -1f)
            )
        ),

        // ---- OCEANIA (2) ----
        CountryGeoData(
            id = "AUS",
            center = GeoPoint(134f, -25f),
            polygons = listOf(
                pts(
                    114.2f, -22f, 122f, -17.5f, 129f, -14f, 136f, -12.5f, 142.5f, -11f,
                    146f, -18f, 153.5f, -27f, 151f, -34f, 147f, -38.2f, 138f, -35.5f,
                    129f, -32f, 121f, -34f, 115f, -34.3f, 113.5f, -26f, 114.2f, -22f
                ),
                // Tasmania
                pts(144.8f, -40.8f, 148.2f, -41f, 147.5f, -43.5f, 145.5f, -43f, 144.8f, -40.8f)
            )
        ),
        CountryGeoData(
            id = "NZL",
            center = GeoPoint(172.5f, -41.5f),
            tapRadiusDeg = 5.5f,
            polygons = listOf(
                pts(172.8f, -34.5f, 178.4f, -37.8f, 175f, -41.3f, 173.8f, -39f, 172.8f, -34.5f),
                pts(172.5f, -40.8f, 174f, -42.5f, 169f, -46.5f, 166.5f, -45.8f, 170f, -43f, 172.5f, -40.8f)
            )
        )
    ).associateBy { it.id }

    fun hitTestCountry(normX: Float, normY: Float, countries: List<String>): String? {
        val geo = unprojectXY(normX, normY)
        // First pass: exact point-in-polygon
        for (id in countries) {
            val data = countriesGeo[id] ?: continue
            if (data.polygons.any { pointInPolygon(geo.lon, geo.lat, it) }) {
                return id
            }
        }
        // Second pass: generous proximity radius for small nations/islands (Israel, Taiwan, Cuba, UAE, etc.)
        var bestId: String? = null
        var bestDist = Float.MAX_VALUE
        for (id in countries) {
            val data = countriesGeo[id] ?: continue
            val dx = abs(geo.lon - data.center.lon)
            val dy = abs(geo.lat - data.center.lat)
            val dist = kotlin.math.sqrt(dx * dx + dy * dy)
            if (dist <= data.tapRadiusDeg && dist < bestDist) {
                bestDist = dist
                bestId = id
            }
        }
        return bestId
    }

    private fun pointInPolygon(lon: Float, lat: Float, poly: List<GeoPoint>): Boolean {
        var inside = false
        var j = poly.lastIndex
        for (i in poly.indices) {
            val xi = poly[i].lon
            val yi = poly[i].lat
            val xj = poly[j].lon
            val yj = poly[j].lat
            val intersect = ((yi > lat) != (yj > lat)) &&
                (lon < (xj - xi) * (lat - yi) / ((yj - yi) + 1e-7f) + xi)
            if (intersect) inside = !inside
            j = i
        }
        return inside
    }
}
