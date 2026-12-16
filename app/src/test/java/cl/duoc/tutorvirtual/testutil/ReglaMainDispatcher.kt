package cl.duoc.tutorvirtual.testutil

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.launch
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/**
 * Los ViewModels usan viewModelScope (hilo principal de Android), que no existe en JUnit.
 * Esta regla reemplaza el hilo principal por uno de prueba antes de cada test.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ReglaMainDispatcher(val dispatcher: TestDispatcher = UnconfinedTestDispatcher()) : TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(dispatcher)
    override fun finished(description: Description) = Dispatchers.resetMain()
}

/**
 * Empieza a observar un StateFlow durante la prueba (como lo haria la pantalla).
 * Sin esto, los StateFlow con WhileSubscribed no calculan su valor.
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun <T> kotlinx.coroutines.test.TestScope.observar(flujo: kotlinx.coroutines.flow.Flow<T>) {
    backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { flujo.collect {} }
}
