package com.example.appcorpaliv

import com.example.appcorpaliv.network.DonacionDto
import com.example.appcorpaliv.network.DonacionesApiService
import com.example.appcorpaliv.network.RetrofitClient
import com.example.appcorpaliv.util.DonacionesValidator
import com.example.appcorpaliv.viewmodel.DonacionesViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.slot
import io.mockk.unmockkAll
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import retrofit2.Response

@OptIn(ExperimentalCoroutinesApi::class)
class DonacionesViewModelTest {

    private lateinit var viewModel: DonacionesViewModel
    private val testDispatcher = StandardTestDispatcher()

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        viewModel = DonacionesViewModel()
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
        unmockkAll()
    }

    @Test
    fun estadoInicialDebeSerInvalido() {
        val state = viewModel.uiState.value
        assertFalse(state.esValido)
        assertEquals(10000, state.monto)
        assertEquals("TARJETA", state.metodoPago)
        assertNull(state.donacionConfirmada)
    }

    @Test
    fun cuandoTarjetaNoCumpleAlgoritmoDeLuhnDebeMarcarError() {
        viewModel.onNumeroTarjetaChanged("1234567812345678")
        val state = viewModel.uiState.value

        assertEquals("Número de tarjeta inválido", state.errorTarjeta)
        assertFalse(state.esValido)
    }

    @Test
    fun cuandoTarjetaEsVisaValidaDebeDetectarMarcaYLimpiarError() {
        viewModel.onNumeroTarjetaChanged("4532015112830366")
        val state = viewModel.uiState.value

        assertEquals("Visa", state.marcaTarjeta)
        assertNull(state.errorTarjeta)
    }

    @Test
    fun cuandoFechaExpiracionEstaVencidaOMesInvalidoDebeMarcarError() {
        assertFalse(DonacionesValidator.esFechaExpiracionVigente("1329", anioActualCorto = 26, mesActual = 11))
        assertFalse(DonacionesValidator.esFechaExpiracionVigente("0525", anioActualCorto = 26, mesActual = 11))
        assertTrue(DonacionesValidator.esFechaExpiracionVigente("0829", anioActualCorto = 26, mesActual = 11))

        viewModel.onFechaExpiracionChanged("0120")
        assertEquals("Fecha inválida o vencida", viewModel.uiState.value.errorFecha)
    }

    @Test
    fun cuandoCvvTieneMenosDe3DigitosDebeMarcarError() {
        viewModel.onCvvChanged("12")
        assertEquals("CVV inválido", viewModel.uiState.value.errorCvv)

        viewModel.onCvvChanged("123")
        assertNull(viewModel.uiState.value.errorCvv)
    }

    @Test
    fun cuandoMetodoEsTransferenciaNoExigeDatosDeTarjeta() {
        viewModel.onMontoChanged(20000)
        viewModel.onNombreChanged("Empresa Solidaria SpA")
        viewModel.onEmailChanged("contacto@empresa.cl")
        viewModel.onMetodoPagoChanged("TRANSFERENCIA")

        assertTrue(viewModel.uiState.value.esValido)
    }

    @Test
    fun cuandoDonacionConTarjetaEsValidaDebeEnviarSoloUltimos4DigitosYConfirmar() = runTest {
        val mockApi = mockk<DonacionesApiService>()
        val dtoCapturado = slot<DonacionDto>()

        mockkObject(RetrofitClient)
        every { RetrofitClient.donacionesApi } returns mockApi

        val respuestaSimulada = DonacionDto(
            id = 15L,
            nombreDonante = "María González",
            email = "maria@correo.cl",
            monto = 10000,
            metodoPago = "TARJETA",
            ultimos4Digitos = "0366",
            estado = "APROBADA"
        )

        coEvery { mockApi.registrarDonacion(capture(dtoCapturado)) } returns Response.success(respuestaSimulada)

        viewModel.onMontoChanged(10000)
        viewModel.onNombreChanged("María González")
        viewModel.onEmailChanged("maria@correo.cl")
        viewModel.onMetodoPagoChanged("TARJETA")
        viewModel.onNumeroTarjetaChanged("4532015112830366")
        viewModel.onTitularChanged("MARIA GONZALEZ")
        viewModel.onFechaExpiracionChanged("0829")
        viewModel.onCvvChanged("123")

        assertTrue(viewModel.uiState.value.esValido)

        viewModel.enviarDonacion()
        advanceUntilIdle()

        coVerify(exactly = 1) { mockApi.registrarDonacion(any()) }
        assertEquals("0366", dtoCapturado.captured.ultimos4Digitos)
        assertEquals("TARJETA", dtoCapturado.captured.metodoPago)
        assertNotNull(viewModel.uiState.value.donacionConfirmada)
        assertEquals("APROBADA", viewModel.uiState.value.donacionConfirmada?.estado)
    }

    @Test
    fun cuandoApiFallaDebeCapturarErrorDeRedSinCaer() = runTest {
        val mockApi = mockk<DonacionesApiService>()

        mockkObject(RetrofitClient)
        every { RetrofitClient.donacionesApi } returns mockApi
        coEvery { mockApi.registrarDonacion(any()) } throws RuntimeException("Connection refused")

        viewModel.onMontoChanged(5000)
        viewModel.onNombreChanged("Carlos Muñoz")
        viewModel.onEmailChanged("carlos@correo.cl")
        viewModel.onMetodoPagoChanged("TRANSFERENCIA")

        viewModel.enviarDonacion()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.donacionConfirmada)
        assertEquals("Connection refused", viewModel.uiState.value.errorRed)
        assertFalse(viewModel.uiState.value.enviando)
    }
}