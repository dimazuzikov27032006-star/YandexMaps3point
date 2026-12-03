package com.example.yandexmaps

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yandex.mapkit.geometry.Point
import kotlinx.coroutines.launch

class MapViewModel : ViewModel() {

    /** Список установленных маркеров (максимум 3 для треугольника) */
    var markers by mutableStateOf<List<MarkerData>>(emptyList())
        private set

    /** Флаг выполнения поиска */
    var isSearching by mutableStateOf(false)
        private set

    /** Сообщение об ошибке поиска */
    var errorMessage by mutableStateOf<String?>(null)
        private set

    /** Координаты точки, к которой нужно плавно перевести камеру */
    var cameraTarget by mutableStateOf<Point?>(null)
        private set

    /** Добавить маркер по клику на карту (4-я точка начинает новый треугольник) */
    fun addMarker(point: Point) {
        markers = if (markers.size >= 3) {
            listOf(MarkerData(point))
        } else {
            markers + MarkerData(point)
        }
    }

    /** Очистить карту */
    fun clearMarkers() {
        markers = emptyList()
        errorMessage = null
    }

    /** Сбросить цель камеры после завершения анимации */
    fun onCameraMoved() {
        cameraTarget = null
    }

    /** Найти адрес через поиск и добавить маркер */
    fun searchAndAddMarker(query: String) {
        if (query.isBlank()) return
        isSearching = true
        errorMessage = null

        viewModelScope.launch {
            val result = GeocoderService.searchAddress(query)
            if (result != null) {
                val (point, title) = result
                markers = if (markers.size >= 3) {
                    listOf(MarkerData(point, title))
                } else {
                    markers + MarkerData(point, title)
                }
                cameraTarget = point
            } else {
                errorMessage = "Адрес или город не найден"
            }
            isSearching = false
        }
    }

    /**
     * Считает расстояние:
     * - для 2 точек: длину отрезка
     * - для 3 точек: периметр треугольника (сумму всех трёх сторон)
     */
    fun getTotalDistance(): Double? {
        return when (markers.size) {
            2 -> haversineMeters(markers[0].point, markers[1].point)
            3 -> {
                val p1 = markers[0].point
                val p2 = markers[1].point
                val p3 = markers[2].point
                haversineMeters(p1, p2) + haversineMeters(p2, p3) + haversineMeters(p3, p1)
            }
            else -> null
        }
    }

    /** Вычисление расстояния между двумя координатами по формуле гаверсинусов (в метрах) */
    private fun haversineMeters(p1: Point, p2: Point): Double {
        val R = 6371000.0
        val lat1 = Math.toRadians(p1.latitude)
        val lat2 = Math.toRadians(p2.latitude)
        val dLat = lat2 - lat1
        val dLon = Math.toRadians(p2.longitude - p1.longitude)

        val a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                Math.cos(lat1) * Math.cos(lat2) *
                Math.sin(dLon / 2) * Math.sin(dLon / 2)
        val c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
        return R * c
    }
}
