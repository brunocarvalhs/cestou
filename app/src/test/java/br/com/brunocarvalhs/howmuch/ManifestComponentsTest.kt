package br.com.brunocarvalhs.howmuch

import android.app.Application
import android.content.pm.ComponentInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Guards against libraries that register components in their manifest without shipping the
 * classes (Crashlytics ca8f7f21: FirebaseUI declared com.facebook.FacebookActivity and the exported
 * CustomTabActivity while the Facebook SDK was compileOnly, so launching them crashed the app).
 * Reads the merged manifest Robolectric loads and requires every declared class to be loadable.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class ManifestComponentsTest {

    private val context = ApplicationProvider.getApplicationContext<Application>()

    @Test
    fun `every component declared in the merged manifest has its class on the classpath`() {
        val info = packageInfo(
            PackageManager.GET_ACTIVITIES or
                PackageManager.GET_SERVICES or
                PackageManager.GET_RECEIVERS or
                PackageManager.GET_PROVIDERS,
        )
        val components: List<ComponentInfo> = listOfNotNull(
            info.activities,
            info.services,
            info.receivers,
            info.providers,
        ).flatMap { it.toList() }

        val missing = components.map { it.name }.filterNot(::isLoadable)

        assertTrue("Declared components to scan", components.isNotEmpty())
        assertTrue("Manifest declares classes that are not in the APK: $missing", missing.isEmpty())
    }

    @Test
    fun `facebook activities from FirebaseUI stay out of the manifest`() {
        val activities = packageInfo(PackageManager.GET_ACTIVITIES)
            .activities.orEmpty()
            .map { it.name }

        assertTrue(
            "Facebook activities came back: $activities",
            activities.none { it.startsWith("com.facebook.") },
        )
    }

    private fun packageInfo(flags: Int): PackageInfo =
        context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.PackageInfoFlags.of(flags.toLong()),
        )

    /**
     * Looks up the class file instead of loading it: a component may legitimately extend a class
     * from a device-provided `<uses-library>` (e.g. ExtensionAppFunctionService), which links on the
     * device but not on the JVM. What crashed in production was the class file itself being absent.
     */
    private fun isLoadable(className: String): Boolean =
        javaClass.classLoader?.getResource(className.replace('.', '/') + ".class") != null
}
