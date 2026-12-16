package com.example.clubsrating.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import org.koin.compose.getKoin
import org.koin.core.parameter.parametersOf

@Composable
inline fun <reified T : Any> rememberKoinGet(): T {
    val koin = getKoin()
    return remember(koin) { RememberedInstance(koin.get<T>()) }.instance
}

@Composable
inline fun <reified T : Any> rememberKoinGet(param: String): T {
    val koin = getKoin()
    return remember(koin, param) { RememberedInstance(koin.get<T> { parametersOf(param) }) }.instance
}

@Composable
inline fun <reified T : Any> rememberKoinGet(
    param1: String,
    param2: String,
): T {
    val koin = getKoin()
    return remember(koin, param1, param2) { RememberedInstance(koin.get<T> { parametersOf(param1, param2) }) }.instance
}

@Composable
inline fun <reified T : Any> rememberKoinGet(
    param1: String,
    param2: List<String>,
): T {
    val koin = getKoin()
    return remember(koin, param1, param2) { RememberedInstance(koin.get<T> { parametersOf(param1, param2) }) }.instance
}

@Composable
inline fun <reified T : Any> rememberKoinGet(
    param1: String,
    param2: List<String>,
    param3: String,
): T {
    val koin = getKoin()
    return remember(koin, param1, param2, param3) {
        RememberedInstance(koin.get<T> { parametersOf(param1, param2, param3) })
    }.instance
}

/** Like `remember`, for an instance built by hand: a ViewModel is cleared when it leaves the composition. */
@Composable
fun <T : Any> rememberCleared(
    key: Any?,
    create: () -> T,
): T = remember(key) { RememberedInstance(create()) }.instance
