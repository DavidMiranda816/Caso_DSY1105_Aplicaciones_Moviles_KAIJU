package app.kaiju.inventory

import app.kaiju.inventory.fakes.FakeMovimientoDao
import app.kaiju.inventory.fakes.FakeProductoDao
import app.kaiju.inventory.model.Producto
import app.kaiju.inventory.model.TipoMovimiento
import app.kaiju.inventory.repository.InventarioRepository
import app.kaiju.inventory.viewmodel.MovimientoViewModel
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class MovimientoViewModelSpec : FunSpec({

    val testDispatcher = UnconfinedTestDispatcher()

    beforeSpec { Dispatchers.setMain(testDispatcher) }
    afterSpec { Dispatchers.resetMain() }

    val productoBase = Producto(
        sku = "PROD-100",
        nombreProducto = "Taza Kaiju",
        descripcion = "Cerámica",
        marca = "Kaiju",
        precio = 5000.0,
        categoria = "Hogar",
        stock = 10,
        estadoProducto = true,
        stockMinimo = 5
    )

    test("codigoLeido establece el producto si existe o muestra error si no existe") {
        val repo = InventarioRepository(FakeProductoDao(listOf(productoBase)), FakeMovimientoDao())
        val viewModel = MovimientoViewModel(repo)

        viewModel.codigoLeido("PROD-100")
        viewModel.estado.value.codigoProducto shouldBe "PROD-100"
        viewModel.estado.value.errorProducto.shouldBeNull()

        viewModel.codigoLeido("NO-EXISTE")
        viewModel.estado.value.errorProducto.shouldNotBeNull()
    }

    test("actualizarCantidad filtra caracteres no numéricos") {
        val repo = InventarioRepository(FakeProductoDao(), FakeMovimientoDao())
        val viewModel = MovimientoViewModel(repo)

        viewModel.actualizarCantidad("12a3b4")
        viewModel.estado.value.cantidad shouldBe "1234"
    }

    test("validarFormulario verifica producto, permisos y motivo obligatorio para ajustes") {
        val repo = InventarioRepository(FakeProductoDao(listOf(productoBase)), FakeMovimientoDao())
        val viewModel = MovimientoViewModel(repo)

        val permisosVendedor = listOf(TipoMovimiento.SALIDA_VENTA)

        viewModel.seleccionarProducto("PROD-100")
        viewModel.actualizarTipo(TipoMovimiento.ENTRADA)
        viewModel.actualizarCantidad("5")

        viewModel.validarFormulario(permisosVendedor).shouldBeFalse()
        viewModel.estado.value.errorTipo shouldBe "No tienes permisos para este tipo de movimiento"

        viewModel.actualizarTipo(TipoMovimiento.SALIDA_VENTA)
        viewModel.validarFormulario(permisosVendedor).shouldBeTrue()

        viewModel.actualizarTipo(TipoMovimiento.AJUSTE)
        viewModel.validarFormulario(TipoMovimiento.todos).shouldBeFalse()
        viewModel.estado.value.errorMotivo shouldBe "El ajuste requiere un motivo"
    }

    test("confirmarMovimiento realiza el movimiento y genera notificación si el stock cae al mínimo") {
        val repo = InventarioRepository(FakeProductoDao(listOf(productoBase.copy(stock = 7))), FakeMovimientoDao())
        val viewModel = MovimientoViewModel(repo)

        viewModel.seleccionarProducto("PROD-100")
        viewModel.actualizarTipo(TipoMovimiento.SALIDA_VENTA)
        viewModel.actualizarCantidad("3")

        viewModel.confirmarMovimiento("Vendedor1", TipoMovimiento.todos)

        viewModel.estado.value.registrado.shouldBeTrue()
        val notificar = viewModel.productoParaNotificar.value
        notificar.shouldNotBeNull()
        notificar.sku shouldBe "PROD-100"
        notificar.stock shouldBe 4

        viewModel.notificacionMostrada()
        viewModel.productoParaNotificar.value.shouldBeNull()
    }

    test("stockResultante calcula el stock según el tipo de movimiento") {
        val repo = InventarioRepository(FakeProductoDao(listOf(productoBase)), FakeMovimientoDao())
        val viewModel = MovimientoViewModel(repo)

        viewModel.stockResultante.value.shouldBeNull()

        viewModel.seleccionarProducto("PROD-100")
        viewModel.actualizarCantidad("4")

        viewModel.actualizarTipo(TipoMovimiento.ENTRADA)
        viewModel.stockResultante.value shouldBe 14

        viewModel.actualizarTipo(TipoMovimiento.SALIDA_VENTA)
        viewModel.stockResultante.value shouldBe 6

        viewModel.actualizarTipo(TipoMovimiento.AJUSTE)
        viewModel.stockResultante.value shouldBe 4
    }
})
