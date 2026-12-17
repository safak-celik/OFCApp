package com.safakcelik.clubsrating.appcheck

import com.google.firebase.appcheck.AppCheckProviderFactory
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

/**
 * Debug builds (emulator, sideloaded): prints a debug secret to Logcat on first start
 * ("Enter this debug secret into the allow list…"), which has to be registered in the Firebase console.
 */
internal fun appCheckProviderFactory(): AppCheckProviderFactory = DebugAppCheckProviderFactory.getInstance()
