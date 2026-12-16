package com.example.clubsrating.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import org.koin.compose.getKoin
import org.koin.core.parameter.parametersOf

@Composable
inline fun <reified T : Any> rememberKoinGet(): T {
    val koin = getKoin()
    return remember(koin) { koin.get<T>() }
}

@Composable
inline fun <reified T : Any> rememberKoinGet(param: String): T {
    val koin = getKoin()
    return remember(koin, param) { koin.get<T> { parametersOf(param) } }
}

@Composable
inline fun <reified T : Any> rememberKoinGet(
    param1: String,
    param2: String,
): T {
    val koin = getKoin()
    return remember(koin, param1, param2) { koin.get<T> { parametersOf(param1, param2) } }
}

@Composable
inline fun <reified T : Any> rememberKoinGet(
    param1: String,
    param2: List<String>,
): T {
    val koin = getKoin()
    return remember(koin, param1, param2) { koin.get<T> { parametersOf(param1, param2) } }
}

@Composable
inline fun <reified T : Any> rememberKoinGet(
    param1: String,
    param2: List<String>,
    param3: String,
): T {
    val koin = getKoin()
    return remember(koin, param1, param2, param3) { koin.get<T> { parametersOf(param1, param2, param3) } }
}
