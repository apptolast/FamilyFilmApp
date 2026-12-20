package com.apptolast.familyfilmapp.ads

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Entry point to Google's User Messaging Platform privacy options form, where users
 * change or withdraw the ads consent they gave at launch. Google requires the app to
 * offer it whenever UMP reports it as required (EEA, UK and Switzerland).
 */
interface AdsPrivacyOptions {
    /** Whether the entry point must be shown. Updated by [refresh] and after the form closes. */
    val isRequired: StateFlow<Boolean>

    /** Re-reads the requirement from UMP (it is only known after the launch consent check). */
    fun refresh()

    /** Shows the privacy options form. */
    fun showForm()
}

/** For previews and tests. */
class NoOpAdsPrivacyOptions(isRequired: Boolean = false) : AdsPrivacyOptions {
    private val _isRequired = MutableStateFlow(isRequired)
    override val isRequired: StateFlow<Boolean> = _isRequired.asStateFlow()
    override fun refresh() = Unit
    override fun showForm() = Unit
}
