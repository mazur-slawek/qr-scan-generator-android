package software.mazur.qrezzy.feature.scanner

import android.content.ActivityNotFoundException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AndroidSharedScannerPlatformServicesTest {
    @Test
    fun `should catch ActivityNotFoundException and forward failure when image picker is missing`() {
        val missingPickerError = ActivityNotFoundException("No Activity found to handle image/*")
        var reportedError: Throwable? = null

        launchImagePicker(
            launch = { throw missingPickerError },
            onFailure = { error -> reportedError = error }
        )

        assertEquals(missingPickerError, reportedError)
    }

    @Test
    fun `should invoke launcher without reporting failure when image picker is available`() {
        var launched = false
        var reportedError: Throwable? = null

        launchImagePicker(
            launch = { launched = true },
            onFailure = { error -> reportedError = error }
        )

        assertTrue(launched)
        assertNull(reportedError)
    }
}
