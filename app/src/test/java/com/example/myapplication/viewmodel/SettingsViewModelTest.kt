package com.example.myapplication.viewmodel

import android.app.Application
import com.example.myapplication.data.SettingsRepository
import com.example.myapplication.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.MockedConstruction
import org.mockito.Mockito.mockConstruction
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

/**
 * SettingsViewModel creates its own SettingsRepository inside the class,
 * so we cannot inject a mock through the constructor.
 * Mockito's mockConstruction() replaces every SettingsRepository created
 * while the test runs, which lets us test the ViewModel without changing app code.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val darkModeFlow = MutableStateFlow(false)
    private val application: Application = mock()
    private lateinit var constructedRepos: MockedConstruction<SettingsRepository>

    @Before
    fun setUp() {
        constructedRepos = mockConstruction(SettingsRepository::class.java) { repo, _ ->
            whenever(repo.darkModeFlow).thenReturn(darkModeFlow)
        }
    }

    @After
    fun tearDown() {
        constructedRepos.close()
    }

    private fun TestScope.createViewModel(): SettingsViewModel {
        val vm = SettingsViewModel(application)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.darkMode.collect { }
        }
        runCurrent()
        return vm
    }

    @Test
    fun darkMode_defaultsToFalse() = runTest {
        val vm = createViewModel()
        assertFalse(vm.darkMode.value)
    }

    @Test
    fun darkMode_followsRepositoryFlow() = runTest {
        val vm = createViewModel()
        darkModeFlow.value = true
        assertTrue(vm.darkMode.value)
        darkModeFlow.value = false
        assertFalse(vm.darkMode.value)
    }

    @Test
    fun setDarkMode_savesValueInRepository() = runTest {
        val vm = createViewModel()
        vm.setDarkMode(true)

        assertEquals(1, constructedRepos.constructed().size)
        verify(constructedRepos.constructed().first()).setDarkMode(true)
    }
}
