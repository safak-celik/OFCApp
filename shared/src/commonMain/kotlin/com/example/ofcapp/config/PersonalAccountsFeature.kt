package com.example.ofcapp.config

/**
 * Gate for the new personal-account flow until the legacy login is removed (cutover).
 * Set once by the platform entry points; currently enabled for debug builds only.
 */
object PersonalAccountsFeature {
    var enabled: Boolean = false
}
