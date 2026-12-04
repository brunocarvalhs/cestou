package br.com.brunocarvalhs.howmuch.feature.products.data.repository

import br.com.brunocarvalhs.howmuch.core.domain.services.StorageService
import br.com.brunocarvalhs.howmuch.feature.products.domain.model.CameraMode
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CameraModeRepositoryImplTest {

    private val storage = mockk<StorageService>(relaxed = true)
    private val repository = CameraModeRepositoryImpl(storage)

    private fun stored(value: String?) {
        coEvery { storage.get(KEY, String::class, any()) } returns value
    }

    @Test
    fun `reads the saved mode`() = runTest {
        stored("PHOTO")

        assertEquals(CameraMode.PHOTO, repository.get())
    }

    @Test
    fun `nothing saved reads as null`() = runTest {
        stored(null)

        assertNull(repository.get())
    }

    @Test
    fun `an unknown stored value reads as null so the default applies`() = runTest {
        stored("QR_CODE")

        assertNull(repository.get())
    }

    @Test
    fun `saves the mode by name`() = runTest {
        repository.save(CameraMode.BARCODE)

        coVerify { storage.save(KEY, "BARCODE") }
    }

    private companion object {
        const val KEY = "camera_mode"
    }
}
