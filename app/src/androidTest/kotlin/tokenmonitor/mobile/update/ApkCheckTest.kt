package tokenmonitor.mobile.update

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Test
import org.junit.runner.RunWith
import tokenmonitor.mobile.BuildConfig
import tokenmonitor.mobile.core.update.UpdateManifest
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** Uses the APKs on the device: the app's own, its test APK (same key, other package) and one of the system's. */
@RunWith(AndroidJUnit4::class)
class ApkCheckTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val check = ApkCheck(context)
    private val own = File(context.applicationInfo.sourceDir)

    @Test
    fun theAnnouncedVersionOfThisAppWithItsKeyPasses() = assertNull(check.problemOf(own, manifest()))

    @Test
    fun anotherVersionThanAnnouncedIsRefused() =
        assertEquals(UpdateFailure.Damaged, check.problemOf(own, manifest(BuildConfig.VERSION_CODE + 1L)))

    @Test
    fun anotherAppIsRefusedEvenWithTheSameKey() {
        val tests = File(instrumentation.context.applicationInfo.sourceDir)

        assertEquals(UpdateFailure.Damaged, check.problemOf(tests, manifest()))
    }

    @Test
    fun whatIsNoApkIsRefused() {
        val file = File(context.cacheDir, "no.apk").apply { writeText("no") }

        assertEquals(UpdateFailure.Damaged, check.problemOf(file, manifest()))
        file.delete()
    }

    @Test
    fun anotherKeyIsNotTakenForTheOwn() {
        val system = context.packageManager.getApplicationInfo("com.android.settings", 0).sourceDir
        val archive = context.packageManager.getPackageArchiveInfo(system, ApkCheck.SIGNATURES)

        assertFalse(check.hasOwnKey(assertNotNull(archive)))
    }

    private fun manifest(versionCode: Long = BuildConfig.VERSION_CODE.toLong()) =
        UpdateManifest(versionCode, BuildConfig.VERSION_NAME, 26, "update.apk", 1, "0".repeat(64), emptyMap())
}
