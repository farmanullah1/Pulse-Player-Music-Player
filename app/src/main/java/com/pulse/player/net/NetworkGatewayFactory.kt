package com.pulse.player.net

import android.content.Context
import com.pulse.player.BuildConfig
import com.pulse.player.data.settings.SettingsStore

object NetworkGatewayFactory {
    fun create(context: Context, settings: SettingsStore): NetworkGateway =
        if (BuildConfig.NETWORK_FEATURES_INCLUDED) {
            FullNetworkGateway(context, settings)
        } else {
            OfflineNetworkGateway()
        }
}
