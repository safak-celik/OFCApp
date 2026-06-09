package com.example.ofcapp.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import org.koin.compose.koinInject
import org.koin.core.parameter.parametersOf

@Composable
inline fun <reified T : Any> rememberKoinGet(): T {
    val resolved: T = koinInject()
    return remember(resolved) { resolved }
}

@Composable
inline fun <reified T : Any> rememberKoinGet(param: String): T {
    val resolved: T = koinInject { parametersOf(param) }
    return remember(param, resolved) { resolved }
}

@Composable
inline fun <reified T : Any> rememberKoinGet(
    param1: String,
    param2: String,
): T {
    val resolved: T = koinInject { parametersOf(param1, param2) }
    return remember(param1, param2, resolved) { resolved }
}

@Composable
inline fun <reified T : Any> rememberKoinGet(
    param1: String,
    param2: List<String>,
): T {
    val resolved: T = koinInject { parametersOf(param1, param2) }
    return remember(param1, param2, resolved) { resolved }
}

@Composable
inline fun <reified T : Any> rememberKoinGet(
    param1: String,
    param2: List<String>,
    param3: String,
): T {
    val resolved: T = koinInject { parametersOf(param1, param2, param3) }
    return remember(param1, param2, param3, resolved) { resolved }
}
