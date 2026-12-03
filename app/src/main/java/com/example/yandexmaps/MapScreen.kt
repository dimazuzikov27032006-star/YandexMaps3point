package com.example.yandexmaps.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.yandexmaps.MapViewModel
import com.example.yandexmaps.ui.theme.AppColors
import com.yandex.mapkit.Animation
import com.yandex.mapkit.MapKitFactory
import com.yandex.mapkit.geometry.LinearRing
import com.yandex.mapkit.geometry.Point
import com.yandex.mapkit.geometry.Polygon
import com.yandex.mapkit.geometry.Polyline
import com.yandex.mapkit.map.CameraPosition
import com.yandex.mapkit.map.InputListener
import com.yandex.mapkit.map.Map
import com.yandex.mapkit.mapview.MapView

@Composable
fun MapScreen(viewModel: MapViewModel = viewModel()) {
    var map by remember { mutableStateOf<Map?>(null) }
    var mapViewRef by remember { mutableStateOf<MapView?>(null) }

    val inputListener = remember {
        object : InputListener {
            override fun onMapTap(map: Map, point: Point) {
                viewModel.addMarker(point)
            }

            override fun onMapLongTap(map: Map, point: Point) {}
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, mapViewRef) {
        val view = mapViewRef ?: return@DisposableEffect onDispose {}
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> view.onStart()
                Lifecycle.Event.ON_STOP -> view.onStop()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            view.onStop()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {

        // Карта
        AndroidView(
            factory = { context ->
                MapView(context).also { view ->
                    MapKitFactory.getInstance().onStart()
                    view.onStart()

                    mapViewRef = view
                    val mapObj = view.mapWindow.map
                    map = mapObj

                    mapObj.move(
                        CameraPosition(Point(55.751244, 37.618423), 12f, 0f, 0f),
                        Animation(Animation.Type.SMOOTH, 1f),
                        null
                    )

                    mapObj.addInputListener(inputListener)
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Отрисовка маркеров, отрезка или треугольника
        LaunchedEffect(viewModel.markers) {
            val m = map ?: return@LaunchedEffect
            val objects = m.mapObjects
            objects.clear()

            viewModel.markers.forEach { marker ->
                val placemark = objects.addPlacemark(marker.point)
                marker.title?.let { placemark.setText(it) }
            }

            when (viewModel.markers.size) {
                2 -> {
                    val p1 = viewModel.markers[0].point
                    val p2 = viewModel.markers[1].point
                    objects.addPolyline(Polyline(listOf(p1, p2)))
                }
                3 -> {
                    val p1 = viewModel.markers[0].point
                    val p2 = viewModel.markers[1].point
                    val p3 = viewModel.markers[2].point

                    val ring = LinearRing(listOf(p1, p2, p3, p1))
                    val polygon = objects.addPolygon(Polygon(ring, emptyList()))
                    polygon.strokeColor = AppColors.TriangleStroke.toArgb()
                    polygon.strokeWidth = 3f
                    polygon.fillColor = AppColors.TriangleFill.toArgb()
                }
            }
        }

        // Перелёт камеры к найденному адресу
        LaunchedEffect(viewModel.cameraTarget) {
            val target = viewModel.cameraTarget ?: return@LaunchedEffect
            val m = map ?: return@LaunchedEffect

            m.move(
                CameraPosition(target, 13f, 0f, 0f),
                Animation(Animation.Type.SMOOTH, 1f),
                null
            )
            viewModel.onCameraMoved()
        }

        // Поиск сверху
        SearchBar(
            isSearching = viewModel.isSearching,
            onSearch = { viewModel.searchAndAddMarker(it) },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(16.dp)
        )

        // Ошибка поиска
        viewModel.errorMessage?.let { error ->
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 90.dp)
                    .background(AppColors.ErrorBackground, RoundedCornerShape(8.dp))
                    .padding(8.dp)
            ) {
                Text(
                    text = error,
                    color = AppColors.ErrorText
                )
            }
        }

        // Расстояние / Периметр треугольника
        viewModel.getTotalDistance()?.let { distance ->
            DistanceBadge(
                distance = distance,
                isTriangle = viewModel.markers.size == 3,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 80.dp)
            )
        }

        // Кнопка «Очистить карту»
        Button(
            onClick = { viewModel.clearMarkers() },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = AppColors.Primary,
                contentColor = AppColors.OnPrimary
            )
        ) {
            Text("Очистить карту")
        }
    }
}
