package com.example.ofcapp.screens.whatsnew

import org.jetbrains.compose.resources.DrawableResource

/**
 * Datenmodell für eine einzelne "What's New"-Seite.
 *
 * @param images     List of DrawableResource.
 * @param title     Kurzer Seitentitel.
 * @param description Längere Beschreibung des neuen Features.
 */
data class NewFeaturePageUiModel(
    val title: String,
    val description: String,
    val images: List<DrawableResource>? = null,
)

