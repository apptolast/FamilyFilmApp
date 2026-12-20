package com.apptolast.familyfilmapp.ads

import com.apptolast.familyfilmapp.firebase.CrashReporter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class IosAdsPrivacyOptions(private val crashReporter: CrashReporter) : AdsPrivacyOptions {

    private val _isRequired = MutableStateFlow(bridge?.isPrivacyOptionsRequired() ?: false)
    override val isRequired: StateFlow<Boolean> = _isRequired.asStateFlow()

    override fun refresh() {
        _isRequired.value = bridge?.isPrivacyOptionsRequired() ?: false
    }

    override fun showForm() {
        val bridge = bridge
        if (bridge == null) {
            crashReporter.log("Ads privacy options skipped: bridge not installed")
            return
        }
        bridge.presentPrivacyOptionsForm { errorMessage ->
            if (errorMessage != null) {
                crashReporter.log("Ads privacy options form error: $errorMessage")
            }
            refresh()
        }
    }

    companion object {
        private var bridge: IosAdsPrivacyOptionsBridge? = null

        fun installBridge(bridge: IosAdsPrivacyOptionsBridge) {
            this.bridge = bridge
        }
    }
}
