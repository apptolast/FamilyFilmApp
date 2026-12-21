package com.apptolast.familyfilmapp.ads

import android.content.Context
import com.apptolast.familyfilmapp.firebase.CrashReporter
import com.apptolast.familyfilmapp.platform.CurrentActivityHolder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AndroidAdsPrivacyOptions(
    context: Context,
    private val activityHolder: CurrentActivityHolder,
    private val crashReporter: CrashReporter,
) : AdsPrivacyOptions {

    private val consentManager = GoogleMobileAdsConsentManager.getInstance(context)

    private val _isRequired = MutableStateFlow(consentManager.isPrivacyOptionsRequired)
    override val isRequired: StateFlow<Boolean> = _isRequired.asStateFlow()

    override fun refresh() {
        _isRequired.value = consentManager.isPrivacyOptionsRequired
    }

    override fun showForm() {
        val activity = activityHolder.current
        if (activity == null) {
            crashReporter.log("Ads privacy options skipped: no foreground activity")
            return
        }
        consentManager.showPrivacyOptionsForm(activity) { formError ->
            if (formError != null) {
                crashReporter.log("Ads privacy options form error ${formError.errorCode}: ${formError.message}")
            }
            refresh()
        }
    }
}
