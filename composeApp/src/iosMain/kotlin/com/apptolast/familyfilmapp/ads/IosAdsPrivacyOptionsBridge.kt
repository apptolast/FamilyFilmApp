package com.apptolast.familyfilmapp.ads

/** Implemented in Swift (iosApp/AdsPrivacyOptionsBridgeImpl.swift) on top of UMP. */
interface IosAdsPrivacyOptionsBridge {
    fun isPrivacyOptionsRequired(): Boolean

    /** Presents the form; `errorMessage` is null when it was shown and dismissed normally. */
    fun presentPrivacyOptionsForm(completion: (errorMessage: String?) -> Unit)
}
