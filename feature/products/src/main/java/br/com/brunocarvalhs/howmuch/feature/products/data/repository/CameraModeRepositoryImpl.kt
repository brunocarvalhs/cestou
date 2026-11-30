package br.com.brunocarvalhs.howmuch.feature.products.data.repository

import br.com.brunocarvalhs.howmuch.core.domain.services.StorageService
import br.com.brunocarvalhs.howmuch.core.domain.services.get
import br.com.brunocarvalhs.howmuch.feature.products.di.CameraModeDataStore
import br.com.brunocarvalhs.howmuch.feature.products.domain.model.CameraMode
import br.com.brunocarvalhs.howmuch.feature.products.domain.repository.CameraModeRepository
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Keeps the mode in the module's own Preferences DataStore (`product_camera_prefs`): a device
 * preference, so neither memory (lost on close) nor Firestore (shared across devices) fits.
 */
@Singleton
internal class CameraModeRepositoryImpl @Inject constructor(
    @CameraModeDataStore private val storage: StorageService
) : CameraModeRepository {

    /** An unknown stored value (e.g. a mode removed in a later version) reads as "never chosen". */
    override suspend fun get(): CameraMode? =
        storage.get<String>(KEY)?.let { stored -> CameraMode.entries.firstOrNull { it.name == stored } }

    override suspend fun save(mode: CameraMode) = storage.save(KEY, mode.name)

    private companion object {
        const val KEY = "camera_mode"
    }
}
