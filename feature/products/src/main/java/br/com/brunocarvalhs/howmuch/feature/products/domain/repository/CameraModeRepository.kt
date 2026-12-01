package br.com.brunocarvalhs.howmuch.feature.products.domain.repository

import br.com.brunocarvalhs.howmuch.feature.products.domain.model.CameraMode

/** The camera mode last chosen on this device, so the camera reopens where the user left it. */
internal interface CameraModeRepository {

    /** Last mode chosen on this device, or null if the user never picked one. */
    suspend fun get(): CameraMode?

    suspend fun save(mode: CameraMode)
}
