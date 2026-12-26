package dev.danielkindl.ocho.ui.settings

import android.content.Context
import androidx.lifecycle.ViewModelStore
import dev.danielkindl.ocho.data.update.DownloadStatus
import dev.danielkindl.ocho.data.update.PendingDownload
import dev.danielkindl.ocho.data.update.PendingDownloadStore
import dev.danielkindl.ocho.data.update.UpdateCheckCache
import dev.danielkindl.ocho.data.update.UpdateDownloader
import dev.danielkindl.ocho.domain.model.AppUpdate
import dev.danielkindl.ocho.domain.model.SemVer
import dev.danielkindl.ocho.domain.model.UpdateChannel
import dev.danielkindl.ocho.domain.model.UpdateConfig
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

/** An update download belongs to the system, so it goes on when Settings closes. */
@OptIn(ExperimentalCoroutinesApi::class)
class UpdateDownloadLifetimeTest {

    private val dispatcher = StandardTestDispatcher()
    private val downloader = mockk<UpdateDownloader>(relaxed = true) {
        every { enqueue(UPDATE) } returns DOWNLOAD_ID
        every { queryStatus(DOWNLOAD_ID) } returns DownloadStatus.InProgress(percent = 40)
    }
    private val pendingDownloads = InMemoryPendingDownloadStore()
    private val settingsScreen = ViewModelStore()

    @Before
    fun setMainDispatcher() = Dispatchers.setMain(dispatcher)

    @After
    fun resetMainDispatcher() = Dispatchers.resetMain()

    @Test
    fun `leaving Settings keeps the download`() = runTest(dispatcher) {
        openSettings().startDownload()
        runCurrent()

        settingsScreen.clear()
        runCurrent()

        verify(exactly = 0) { downloader.remove(any()) }
        assertEquals(DOWNLOAD_ID, pendingDownloads.read()?.downloadId)
    }

    @Test
    fun `coming back to Settings shows the download again`() = runTest(dispatcher) {
        openSettings().startDownload()
        runCurrent()
        settingsScreen.clear()
        runCurrent()

        val reopened = openSettings()
        runCurrent()

        assertEquals(UpdateUiState.Downloading(UPDATE, progressPercent = 40), reopened.uiState.value)
        settingsScreen.clear()
    }

    @Test
    fun `a download that breaks is removed`() = runTest(dispatcher) {
        every { downloader.queryStatus(DOWNLOAD_ID) } throws IOException("no download manager")

        val viewModel = openSettings()
        viewModel.startDownload()
        runCurrent()

        verify(exactly = 1) { downloader.remove(DOWNLOAD_ID) }
        assertNull(pendingDownloads.read())
        assertEquals(UpdateUiState.Error("no download manager"), viewModel.uiState.value)
    }

    private fun openSettings(): UpdateViewModel {
        val viewModel = UpdateViewModel(
            context = mockk<Context>(relaxed = true),
            updateConfig = UpdateConfig(REPOSITORY, UpdateChannel.Stable, SemVer(3, 5, 0)),
            updateRepository = mockk(),
            updateDownloader = downloader,
            apkInstaller = mockk(),
            updateCheckCache = UpdateCheckCache().apply { set(UPDATE) },
            pendingDownloadStore = pendingDownloads,
        )
        settingsScreen.put("update", viewModel)
        return viewModel
    }

    private class InMemoryPendingDownloadStore : PendingDownloadStore {
        private var pending: PendingDownload? = null

        override suspend fun read(): PendingDownload? = pending

        override suspend fun write(download: PendingDownload) {
            pending = download
        }

        override suspend fun clear() {
            pending = null
        }
    }

    private companion object {
        const val DOWNLOAD_ID = 17L
        const val REPOSITORY = "daniel-kindl/ocho"
        val UPDATE = AppUpdate(
            version = SemVer(3, 6, 0),
            tagName = "v3.6.0",
            downloadUrl = "https://github.com/daniel-kindl/ocho/releases/download/v3.6.0/app-github-release.apk",
            releaseNotes = "",
        )
    }
}
