package software.mazur.qrezzy.di

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUUID
import software.mazur.qrezzy.domain.qr.model.Qr
import software.mazur.qrezzy.domain.qr.model.QrSource
import software.mazur.qrezzy.domain.qr.model.QrType
import software.mazur.qrezzy.domain.qr.model.style.QrErrorCorrection
import software.mazur.qrezzy.domain.qr.model.style.QrPatternStyle
import software.mazur.qrezzy.domain.qr.model.style.QrStyle

@OptIn(ExperimentalForeignApi::class)
class IosAppGraphIntegrationTest {
    @Test
    fun `should persist qr record across recreated IosAppGraph instances using production database factory`() = runTest {
        val tempDirectory = createTempDirectory()
        val expectedQr = Qr(
            type = QrType.URL,
            source = QrSource.GENERATED,
            content = "https://qrezzy.app/ios-graph-test",
            createdAt = 1700000042000L,
            isFavorite = true,
            style = QrStyle(
                qrColor = 0xFF123456,
                backgroundColor = 0xFFFAFAFA,
                patternStyle = QrPatternStyle.ROUNDED,
                errorCorrection = QrErrorCorrection.HIGH
            )
        )

        try {
            val savedId = createIosAppGraph(tempDirectory).let { firstGraph ->
                try {
                    firstGraph.qrRepository.save(expectedQr)
                } finally {
                    firstGraph.database.close()
                }
            }
            assertTrue(savedId > 0L)

            createIosAppGraph(tempDirectory).let { secondGraph ->
                try {
                    val loadedById = secondGraph.qrRepository.getById(savedId)
                    assertNotNull(loadedById)
                    assertEquals(expectedQr.copy(id = savedId), loadedById)
                    assertEquals(listOf(expectedQr.copy(id = savedId)), secondGraph.qrRepository.observeAll().first())
                } finally {
                    secondGraph.database.close()
                }
            }
        } finally {
            removeDirectory(tempDirectory)
        }
    }

    @Test
    fun `should persist onboarding completion across recreated IosAppGraph instances`() = runTest {
        val tempDirectory = createTempDirectory()

        try {
            createIosAppGraph(tempDirectory).let { firstGraph ->
                try {
                    firstGraph.initializeAppSettingsUseCase()
                    assertFalse(firstGraph.observeAppSettingsUseCase().first().introShown)
                    assertFalse(firstGraph.observeAppSettingsUseCase().first().onboardingCompleted)
                    firstGraph.setIntroShownUseCase(true)
                    assertTrue(firstGraph.observeAppSettingsUseCase().first().introShown)
                    assertFalse(firstGraph.observeAppSettingsUseCase().first().onboardingCompleted)
                    firstGraph.setOnboardingCompletedUseCase(true)
                    assertTrue(firstGraph.observeAppSettingsUseCase().first().onboardingCompleted)
                } finally {
                    firstGraph.database.close()
                }
            }

            createIosAppGraph(tempDirectory).let { secondGraph ->
                try {
                    secondGraph.initializeAppSettingsUseCase()
                    val persisted = secondGraph.observeAppSettingsUseCase().first()
                    assertTrue(persisted.introShown)
                    assertTrue(persisted.onboardingCompleted)
                } finally {
                    secondGraph.database.close()
                }
            }
        } finally {
            removeDirectory(tempDirectory)
        }
    }

    private fun createTempDirectory(): String {
        val path = "${NSTemporaryDirectory()}qrezzy_ios_graph_${NSUUID().UUIDString}"
        val created = NSFileManager.defaultManager.createDirectoryAtPath(
            path = path,
            withIntermediateDirectories = true,
            attributes = null,
            error = null
        )
        check(created) { "Failed to create temporary iOS test directory at $path" }
        return path
    }

    private fun removeDirectory(path: String) {
        val fileManager = NSFileManager.defaultManager
        if (fileManager.fileExistsAtPath(path)) {
            fileManager.removeItemAtPath(path, null)
        }
    }
}
