package com.example.clubsrating.config

import com.example.clubsrating.base.BaseViewState

data class AppConfigViewState(val isLoading: Boolean = true, val isAppActive: Boolean = true, val isUpdateRequired: Boolean = false) : BaseViewState
