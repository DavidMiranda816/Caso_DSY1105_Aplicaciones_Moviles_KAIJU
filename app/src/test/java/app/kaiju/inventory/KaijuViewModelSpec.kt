package app.kaiju.inventory

import app.kaiju.inventory.fakes.FakeMovimientoDao
import app.kaiju.inventory.fakes.FakeProductoDao
import app.kaiju.inventory.model.Producto
import app.kaiju.inventory.repository.InventarioRepository
import app.kaiju.inventory.viewmodel.KaijuViewModel
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class KaijuViewModelSpec : FunSpec({

    val testDispatcher = UnconfinedTestDispatcher()

    beforeSpec { Dispatchers.setMain(testDispatcher) }
    afterSpec { Dispatchers.resetMain() }

    val prodExistente = Producto(
        sku = "KAIJU-01",
        nombreProducto = "Polera Kaiju",
        descripcion = "Algodón",
        marca = "Kaiju",
        precio = 15000.0,
        categoria = "Ropa",
        stock = 5,
        estadoProducto = true,
        stockMinimo = 5
    )

    test("validarFormulario detecta campos requeridos y formatos incorrectos") {
        val repo = InventarioRepository(FakeProductoDao(listOf(prodExistente)), FakeMovimientoDao())
        val viewModel = KaijuViewModel(repo)

        viewModel.validarFormulario().shouldBeFalse()
        val errores = viewModel.estadoFormulario.value.errores
        errores.errorSku.shouldNotBeNull()
        errores.errorNombre.shouldNotBeNull()
        errores.errorCategoria.shouldNotBeNull()

        viewModel.actualizarSku("NUEVO-SKU")
        viewModel.actualizarNombre("Polera Godzilla")
        viewModel.actualizarCategoria("Ropa")
        viewModel.actualizarPrecio("19990")
        viewModel.actualizarStock("10")
        viewModel.actualizarStockMinimo("3")

        viewModel.validarFormulario().shouldBeTrue()
    }

    test("validarFormulario rechaza SKU duplicado cuando no es edición") {
        val repo = InventarioRepository(FakeProductoDao(listOf(prodExistente)), FakeMovimientoDao())
        val viewModel = KaijuViewModel(repo)

        viewModel.actualizarSku("KAIJU-01")
        viewModel.actualizarNombre("Polera")
        viewModel.actualizarCategoria("Ropa")
        viewModel.actualizarPrecio("1000")
        viewModel.actualizarStock("5")
        viewModel.actualizarStockMinimo("1")

        viewModel.validarFormulario().shouldBeFalse()
        viewModel.estadoFormulario.value.errores.errorSku shouldBe "Ya existe un producto con ese SKU"
    }

    test("cargarParaEditar carga los datos del producto en el estado del formulario") {
        val repo = InventarioRepository(FakeProductoDao(listOf(prodExistente)), FakeMovimientoDao())
        val viewModel = KaijuViewModel(repo)

        viewModel.cargarParaEditar("KAIJU-01")

        val state = viewModel.estadoFormulario.value
        state.esEdicion.shouldBeTrue()
        state.sku shouldBe "KAIJU-01"
        state.nombreProducto shouldBe "Polera Kaiju"
        state.precio shouldBe "15000"
    }

    test("estaEnAlerta identifica cuándo el stock está bajo o igual al mínimo") {
        val repo = InventarioRepository(FakeProductoDao(), FakeMovimientoDao())
        val viewModel = KaijuViewModel(repo)

        viewModel.estaEnAlerta(prodExistente.copy(stock = 5, stockMinimo = 5)).shouldBeTrue()
        viewModel.estaEnAlerta(prodExistente.copy(stock = 2, stockMinimo = 5)).shouldBeTrue()
        viewModel.estaEnAlerta(prodExistente.copy(stock = 10, stockMinimo = 5)).shouldBeFalse()
    }

    test("guardarProducto limpia el formulario al guardar exitosamente") {
        val repo = InventarioRepository(FakeProductoDao(), FakeMovimientoDao())
        val viewModel = KaijuViewModel(repo)

        viewModel.actualizarSku("SKU-99")
        viewModel.actualizarNombre("Figura Mechagodzilla")
        viewModel.actualizarCategoria("Figuras")
        viewModel.actualizarPrecio("45000")
        viewModel.actualizarStock("3")
        viewModel.actualizarStockMinimo("1")

        var guardado = false
        viewModel.guardarProducto { guardado = true }

        guardado.shouldBeTrue()
        viewModel.estadoFormulario.value.sku shouldBe ""
    }

    test("productosFiltrados filtra por texto y por categoría") {
        val otro = prodExistente.copy(sku = "KAIJU-02", nombreProducto = "Taza Mothra", categoria = "Hogar")
        val repo = InventarioRepository(FakeProductoDao(listOf(prodExistente, otro)), FakeMovimientoDao())
        val viewModel = KaijuViewModel(repo)

        viewModel.actualizarBusqueda("taza")
        viewModel.productosFiltrados.value.map { it.sku } shouldBe listOf("KAIJU-02")

        viewModel.actualizarBusqueda("")
        viewModel.seleccionarCategoria("Ropa")
        viewModel.productosFiltrados.value.map { it.sku } shouldBe listOf("KAIJU-01")
    }
})
