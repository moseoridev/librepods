package me.kavishdevar.librepods.presentation.screens.apple

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import me.kavishdevar.librepods.R
import me.kavishdevar.librepods.core.devices.AirPodsModel
import me.kavishdevar.librepods.core.devices.AppleMetadata

@Composable
internal fun localizedAirPodsModelName(metadata: AppleMetadata): String =
    if (metadata.model == AirPodsModel.AIRPODS_5_WCC) {
        stringResource(R.string.airpods_5_wireless_charging_model_name)
    } else {
        metadata.modelName
    }
