package com.example.yandexmaps

import com.yandex.mapkit.geometry.BoundingBox
import com.yandex.mapkit.geometry.Geometry
import com.yandex.mapkit.geometry.Point
import com.yandex.mapkit.search.Response
import com.yandex.mapkit.search.SearchFactory
import com.yandex.mapkit.search.SearchManagerType
import com.yandex.mapkit.search.SearchOptions
import com.yandex.mapkit.search.Session
import com.yandex.runtime.Error
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

object GeocoderService {

    private val searchManager by lazy {
        SearchFactory.getInstance().createSearchManager(SearchManagerType.COMBINED)
    }

    private var activeSession: Session? = null

    suspend fun searchAddress(query: String): Pair<Point, String>? =
        suspendCancellableCoroutine { continuation ->
            if (query.isBlank()) {
                continuation.resume(null)
                return@suspendCancellableCoroutine
            }

            val searchArea = Geometry.fromBoundingBox(
                BoundingBox(
                    Point(41.0, 19.0),
                    Point(82.0, 180.0)
                )
            )

            val options = SearchOptions().apply {
                resultPageSize = 1
            }

            activeSession?.cancel()
            activeSession = searchManager.submit(
                query.trim(),
                searchArea,
                options,
                object : Session.SearchListener {
                    override fun onSearchResponse(response: Response) {
                        val firstItem = response.collection.children.firstOrNull()?.obj
                        val point = firstItem?.geometry?.firstOrNull()?.point
                        val title = firstItem?.name ?: query.trim()

                        if (continuation.isActive) {
                            continuation.resume(if (point != null) point to title else null)
                        }
                    }

                    override fun onSearchError(error: Error) {
                        if (continuation.isActive) {
                            continuation.resume(null)
                        }
                    }
                }
            )

            continuation.invokeOnCancellation {
                activeSession?.cancel()
            }
        }
}
