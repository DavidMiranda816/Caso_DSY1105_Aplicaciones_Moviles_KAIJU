package app.kaiju.inventory

import app.kaiju.inventory.data.model.UsuarioResponse
import app.kaiju.inventory.model.Rol
import app.kaiju.inventory.repository.UsuarioRepository
import app.kaiju.inventory.viewmodel.UsuariosViewModel
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import okhttp3.ResponseBody
import retrofit2.HttpException
import retrofit2.Response

@OptIn(ExperimentalCoroutinesApi::class)
class UsuariosViewModelSpec : FunSpec({

    val testDispatcher = UnconfinedTestDispatcher()

    beforeSpec { Dispatchers.setMain(testDispatcher) }
    afterSpec { Dispatchers.resetMain() }

    val userResp = UsuarioResponse(
        id = 1,
        nombre = "Rocío",
        correo = "rocio@kaiju.cl",
        rol = "ADMIN",
        activo = true,
        fechaCreacion = null
    )

    test("cargar actualiza la lista de usuarios al responder exitosamente") {
        val repo = mockk<UsuarioRepository>()
        coEvery { repo.listar("token-jwt") } returns Result.success(listOf(userResp))

        val viewModel = UsuariosViewModel(repo)
        viewModel.cargar("token-jwt")

        val state = viewModel.uiState.value
        state.cargando.shouldBeFalse()
        state.error.shouldBeNull()
        state.usuarios.size shouldBe 1
        state.usuarios.first().nombre shouldBe "Rocío"
    }

    test("crear valida contraseña mínima de 8 caracteres") {
        val repo = mockk<UsuarioRepository>()
        val viewModel = UsuariosViewModel(repo)

        viewModel.crear("token-jwt", "Daniel", "daniel@kaiju.cl", "123", Rol.VENDEDOR) {}

        val state = viewModel.uiState.value
        state.error shouldBe "Completa todos los campos. La contraseña debe tener al menos 8 caracteres"
    }

    test("editar rechaza campos vacíos") {
        val repo = mockk<UsuarioRepository>()
        val viewModel = UsuariosViewModel(repo)

        viewModel.editar("token-jwt", 1, "", "correo@ejemplo.cl") {}

        val state = viewModel.uiState.value
        state.error shouldBe "El nombre y el correo son obligatorios"
    }

    test("limpiarError elimina el mensaje de error del estado") {
        val repo = mockk<UsuarioRepository>()
        val viewModel = UsuariosViewModel(repo)

        viewModel.editar("token-jwt", 1, "", "") {}
        viewModel.uiState.value.error.shouldNotBeNull()

        viewModel.limpiarError()
        viewModel.uiState.value.error.shouldBeNull()
    }

    test("modificar mapea correctamente el error HTTP 409 de correo duplicado") {
        val repo = mockk<UsuarioRepository>()
        val http409 = HttpException(Response.error<Any>(409, ResponseBody.create(null, "")))

        coEvery { repo.crear("token", "David", "david@kaiju.cl", "password123", Rol.ADMINISTRADOR) } returns Result.failure(http409)

        val viewModel = UsuariosViewModel(repo)
        viewModel.crear("token", "David", "david@kaiju.cl", "password123", Rol.ADMINISTRADOR) {}

        viewModel.uiState.value.error shouldBe "El correo ya está registrado"
    }

    test("desactivar llama al repositorio y recarga la lista") {
        val repo = mockk<UsuarioRepository>()
        coEvery { repo.desactivar("token", 2) } returns Result.success(Unit)
        coEvery { repo.listar("token") } returns Result.success(listOf(userResp.copy(id = 2, activo = false)))

        val viewModel = UsuariosViewModel(repo)
        viewModel.desactivar("token", 2)

        coVerify { repo.desactivar("token", 2) }
        viewModel.uiState.value.usuarios.first().activo.shouldBeFalse()
    }

    test("eliminar llama al repositorio y el usuario deja de aparecer") {
        val repo = mockk<UsuarioRepository>()
        coEvery { repo.eliminar("token", 2) } returns Result.success(Unit)
        coEvery { repo.listar("token") } returns Result.success(listOf(userResp))

        val viewModel = UsuariosViewModel(repo)
        viewModel.eliminar("token", 2)

        coVerify { repo.eliminar("token", 2) }
        viewModel.uiState.value.usuarios.none { it.id == 2L } shouldBe true
    }
})
