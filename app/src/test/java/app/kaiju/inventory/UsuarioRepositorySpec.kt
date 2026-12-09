package app.kaiju.inventory

import app.kaiju.inventory.data.model.UsuarioAltaRequest
import app.kaiju.inventory.data.model.UsuarioResponse
import app.kaiju.inventory.data.model.UsuarioUpdateRequest
import app.kaiju.inventory.data.remote.RetrofitClient
import app.kaiju.inventory.data.remote.UsuarioApiService
import app.kaiju.inventory.model.Rol
import app.kaiju.inventory.repository.UsuarioRepository
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkObject
import java.io.IOException

class UsuarioRepositorySpec : FunSpec({

    val servicio = mockk<UsuarioApiService>()

    beforeSpec {
        mockkObject(RetrofitClient)
        every { RetrofitClient.usuarioService } returns servicio
    }
    afterSpec { unmockkObject(RetrofitClient) }

    fun usuario(id: Long, rol: String, activo: Boolean = true) =
        UsuarioResponse(id, "Usuario $id", "u$id@kaiju.cl", rol, activo, null)

    test("listar envía el token Bearer y oculta los roles que la app no maneja") {
        coEvery { servicio.listarUsuarios("Bearer abc") } returns listOf(
            usuario(1, "ADMIN"),
            usuario(2, "CLIENTE"),
            usuario(3, "VENDEDOR", activo = false)
        )

        val resultado = UsuarioRepository().listar("abc")

        resultado.getOrThrow().map { it.id } shouldBe listOf(1L, 3L)
    }

    test("crear envía el código del rol al backend") {
        val request = UsuarioAltaRequest("Carla", "carla@kaiju.cl", "12345678", "VENDEDOR")
        coEvery { servicio.crearUsuario("Bearer abc", request) } returns usuario(4, "VENDEDOR")

        val resultado = UsuarioRepository().crear("abc", "Carla", "carla@kaiju.cl", "12345678", Rol.VENDEDOR)

        resultado.getOrThrow().id shouldBe 4L
    }

    test("editar, desactivar y eliminar llaman al endpoint correspondiente") {
        coEvery {
            servicio.actualizarUsuario("Bearer abc", 2, UsuarioUpdateRequest("Ana", "ana@kaiju.cl"))
        } returns usuario(2, "ADMIN")
        coEvery { servicio.desactivarUsuario("Bearer abc", 2) } returns Unit
        coEvery { servicio.eliminarUsuario("Bearer abc", 2) } returns Unit

        val repo = UsuarioRepository()

        repo.editar("abc", 2, "Ana", "ana@kaiju.cl").isSuccess.shouldBeTrue()
        repo.desactivar("abc", 2).isSuccess.shouldBeTrue()
        repo.eliminar("abc", 2).isSuccess.shouldBeTrue()
        coVerify { servicio.desactivarUsuario("Bearer abc", 2) }
        coVerify { servicio.eliminarUsuario("Bearer abc", 2) }
    }

    test("un error de red se devuelve como Result.failure") {
        coEvery { servicio.listarUsuarios(any()) } throws IOException("Sin red")

        val resultado = UsuarioRepository().listar("abc")

        resultado.isFailure.shouldBeTrue()
        (resultado.exceptionOrNull() is IOException).shouldBeTrue()
    }
})
