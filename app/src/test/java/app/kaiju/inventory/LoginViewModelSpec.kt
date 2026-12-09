package app.kaiju.inventory

import app.kaiju.inventory.data.model.LoginResponse
import app.kaiju.inventory.data.model.UsuarioResponse
import app.kaiju.inventory.repository.AuthRepository
import app.kaiju.inventory.viewmodel.LoginViewModel
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import okhttp3.MediaType
import okhttp3.ResponseBody
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelSpec : FunSpec({

    val testDispatcher = UnconfinedTestDispatcher()

    beforeSpec { Dispatchers.setMain(testDispatcher) }
    afterSpec { Dispatchers.resetMain() }

    test("alCambiarCorreo y alCambiarContrasena actualizan el estado y limpian errores") {
        val repo = mockk<AuthRepository>()
        val viewModel = LoginViewModel(repo)

        viewModel.alCambiarCorreo("admin@kaiju.cl")
        viewModel.loginEstado.value.correo shouldBe "admin@kaiju.cl"

        viewModel.alCambiarContrasena("12345678")
        viewModel.loginEstado.value.contrasena shouldBe "12345678"
    }

    test("iniciarSesion rechaza campos vacíos") {
        val repo = mockk<AuthRepository>()
        val viewModel = LoginViewModel(repo)

        viewModel.iniciarSesion { true }

        viewModel.errorLogin.value.errorCorreo shouldBe "Ingresa tu correo"
        viewModel.errorLogin.value.errorContrasena shouldBe "Ingresa tu contraseña"
        viewModel.loginEstado.value.inicioCompletado.shouldBeFalse()
    }

    test("iniciarSesion exitoso limpia la contraseña y completa el inicio") {
        val repo = mockk<AuthRepository>()
        val response = LoginResponse("jwt-123", "Bearer", UsuarioResponse(1, "Admin", "admin@kaiju.cl", "ADMIN", true, null))

        coEvery { repo.login("admin@kaiju.cl", "12345678") } returns Result.success(response)

        val viewModel = LoginViewModel(repo)
        viewModel.alCambiarCorreo("admin@kaiju.cl")
        viewModel.alCambiarContrasena("12345678")

        var callbackInvocado = false
        viewModel.iniciarSesion {
            callbackInvocado = true
            true
        }

        callbackInvocado.shouldBeTrue()
        viewModel.loginEstado.value.inicioCompletado.shouldBeTrue()
        viewModel.loginEstado.value.contrasena shouldBe ""
        viewModel.errorLogin.value.mensajeError.shouldBeNull()
    }

    test("iniciarSesion maneja error 401 de credenciales incorrectas") {
        val repo = mockk<AuthRepository>()
        val http401 = HttpException(Response.error<Any>(401, ResponseBody.create(null, "")))

        coEvery { repo.login("admin@kaiju.cl", "wrong") } returns Result.failure(http401)

        val viewModel = LoginViewModel(repo)
        viewModel.alCambiarCorreo("admin@kaiju.cl")
        viewModel.alCambiarContrasena("wrong")

        viewModel.iniciarSesion { true }

        viewModel.loginEstado.value.inicioCompletado.shouldBeFalse()
        viewModel.errorLogin.value.mensajeError shouldBe "Correo o contraseña incorrectos"
    }

    test("iniciarSesion maneja error de red (IOException)") {
        val repo = mockk<AuthRepository>()

        coEvery { repo.login("admin@kaiju.cl", "12345678") } returns Result.failure(IOException("Sin red"))

        val viewModel = LoginViewModel(repo)
        viewModel.alCambiarCorreo("admin@kaiju.cl")
        viewModel.alCambiarContrasena("12345678")

        viewModel.iniciarSesion { true }

        viewModel.errorLogin.value.mensajeError shouldBe "No se pudo conectar con el backend"
    }
})
