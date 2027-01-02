package com.jksalcedo.librefind.ui.dashboard

import com.jksalcedo.librefind.data.local.PreferencesManager
import com.jksalcedo.librefind.domain.model.AppItem
import com.jksalcedo.librefind.domain.model.AppStatus
import com.jksalcedo.librefind.domain.repository.AppRepository
import com.jksalcedo.librefind.domain.repository.IgnoredAppsRepository
import com.jksalcedo.librefind.domain.repository.ReclassifiedAppsRepository
import com.jksalcedo.librefind.domain.usecase.ScanInventoryUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val scanInventoryUseCase: ScanInventoryUseCase = mockk()
    private val ignoredAppsRepository: IgnoredAppsRepository = mockk()
    private val reclassifiedAppsRepository: ReclassifiedAppsRepository = mockk()
    private val appRepository: AppRepository = mockk(relaxed = true)
    private val preferencesManager: PreferencesManager = mockk()

    private val consentGranted = MutableStateFlow(false)
    private val hideSystemPackages = MutableStateFlow(true)

    private val installedApps = listOf(
        AppItem("com.test.foss", "FOSS", AppStatus.FOSS, null),
        AppItem("com.test.prop", "Prop", AppStatus.PROP, null),
        AppItem("com.test.pwa", "PWA", AppStatus.PWA, null)
    )

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        every { ignoredAppsRepository.getIgnoredPackageNames() } returns flowOf(emptyList())
        every { reclassifiedAppsRepository.getReclassifiedApps() } returns flowOf(emptyMap())
        every { preferencesManager.observeHideSystemPackages() } returns hideSystemPackages
        every { preferencesManager.observeNetworkConsentGranted() } returns consentGranted
        every { preferencesManager.getNetworkConsentGranted() } answers { consentGranted.value }
        every { preferencesManager.getOrCreateDeviceId() } returns "device-id"
        every { preferencesManager.getAppVersion() } returns "1.0"
        coEvery { scanInventoryUseCase() } returns flowOf(installedApps)
        coEvery {
            appRepository.submitScanStats(
                any(), any(), any(), any(), any(), any()
            )
        } returns Result.success(Unit)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `does not submit scan stats when network consent is denied`() = runTest(testDispatcher) {
        DashboardViewModel(
            scanInventoryUseCase,
            ignoredAppsRepository,
            reclassifiedAppsRepository,
            appRepository,
            preferencesManager
        )

        advanceUntilIdle()

        verify(exactly = 0) { preferencesManager.getOrCreateDeviceId() }
        coVerify(exactly = 0) {
            appRepository.submitScanStats(any(), any(), any(), any(), any(), any())
        }
    }

    @Test
    fun `submits scan stats after network consent is granted`() = runTest(testDispatcher) {
        DashboardViewModel(
            scanInventoryUseCase,
            ignoredAppsRepository,
            reclassifiedAppsRepository,
            appRepository,
            preferencesManager
        )

        advanceUntilIdle()
        coVerify(exactly = 0) {
            appRepository.submitScanStats(any(), any(), any(), any(), any(), any())
        }

        consentGranted.value = true
        advanceUntilIdle()

        coVerify(exactly = 1) {
            appRepository.submitScanStats(
                "device-id",
                1,
                1,
                0,
                1,
                "1.0"
            )
        }
    }
}
