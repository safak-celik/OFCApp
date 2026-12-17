package com.example.clubsrating.core.data.network

/**
 * The servers the app talks to. Production unless a build says otherwise at startup, before the first request:
 * only the Android `staging` build does, to run against the test project and its fake EA API.
 */
object AppEnvironment {
    private const val PRODUCTION_EA_API = "https://proclubs.ea.com/api/fc"
    private const val PRODUCTION_EA_PAGES = "https://www.ea.com/de-de/games/ea-sports-fc/clubs"
    private const val PRODUCTION_FUNCTIONS = "https://us-central1-ofcapp.cloudfunctions.net"

    var eaApiBaseUrl: String = PRODUCTION_EA_API
        private set
    var eaPagesBaseUrl: String = PRODUCTION_EA_PAGES
        private set
    var cloudFunctionsBaseUrl: String = PRODUCTION_FUNCTIONS
        private set

    fun useTestProject(projectId: String) {
        require(projectId.isNotBlank() && projectId != "ofcapp") { "The test environment must not use the production project." }
        cloudFunctionsBaseUrl = "https://us-central1-$projectId.cloudfunctions.net"
        eaApiBaseUrl = "$cloudFunctionsBaseUrl/fakeEa/api/fc"
        eaPagesBaseUrl = "$cloudFunctionsBaseUrl/fakeEa/clubs"
    }

    internal fun reset() {
        eaApiBaseUrl = PRODUCTION_EA_API
        eaPagesBaseUrl = PRODUCTION_EA_PAGES
        cloudFunctionsBaseUrl = PRODUCTION_FUNCTIONS
    }
}
