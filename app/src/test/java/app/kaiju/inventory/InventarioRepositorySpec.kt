package app.kaiju.inventory

import app.kaiju.inventory.fakes.FakeMovimientoDao
import app.kaiju.inventory.fakes.FakeProductoDao
import app.kaiju.inventory.model.Producto
import app.kaiju.inventory.model.TipoMovimiento
import app.kaiju.inventory.repository.DatosDePrueba
import app.kaiju.inventory.repository.InventarioRepository
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first

class InventarioRepositorySpec : FunSpec({

    val productoTest = Producto(
        sku = "TEST-01",
        nombreProducto = "Producto Test",
        descripcion = "Descripción",
        marca = "Kaiju",
        precio = 1000.0,
        categoria = "Categoría Test",
        stock = 10,
        estadoProducto = true,
        stockMinimo = 2
    )

    test("sembrarSiVacio siembra datos iniciales solo cuando la base de datos está vacía") {
        val fakeProductoDao = FakeProductoDao(emptyList())
        val fakeMovimientoDao = FakeMovimientoDao()
        val repository = InventarioRepository(fakeProductoDao, fakeMovimientoDao)

        repository.sembrarSiVacio()
        fakeProductoDao.contar() shouldBe DatosDePrueba.productos.size

        // Si se llama de nuevo no vuelve a sembrar
        repository.sembrarSiVacio()
        fakeProductoDao.contar() shouldBe DatosDePrueba.productos.size
    }

    test("crear guarda un producto nuevo o retorna error si el SKU ya existe activo") {
        val fakeProductoDao = FakeProductoDao(listOf(productoTest))
        val fakeMovimientoDao = FakeMovimientoDao()
        val repository = InventarioRepository(fakeProductoDao, fakeMovimientoDao)

        val errorNuevo = repository.crear(productoTest.copy(sku = "NUEVO-01"))
        errorNuevo.shouldBeNull()

        val errorDuplicado = repository.crear(productoTest)
        errorDuplicado shouldBe "Ya existe un producto con ese SKU"
    }

    test("eliminar realiza una baja lógica marcando estadoProducto en false") {
        val fakeProductoDao = FakeProductoDao(listOf(productoTest))
        val fakeMovimientoDao = FakeMovimientoDao()
        val repository = InventarioRepository(fakeProductoDao, fakeMovimientoDao)

        repository.eliminar("TEST-01")
        val encontrado = fakeProductoDao.buscar("TEST-01")
        encontrado.shouldNotBeNull()
        encontrado.estadoProducto.shouldBeFalse()
    }

    test("registrarMovimiento valida tipo, cantidad, motivo y stock disponible") {
        val fakeProductoDao = FakeProductoDao(listOf(productoTest))
        val fakeMovimientoDao = FakeMovimientoDao()
        val repository = InventarioRepository(fakeProductoDao, fakeMovimientoDao)

        // Tipo no válido
        repository.registrarMovimiento("TEST-01", "INVALIDO", 5, "", "", "User") shouldBe "Tipo de movimiento no válido"

        // Cantidad negativa o cero para entrada
        repository.registrarMovimiento("TEST-01", TipoMovimiento.ENTRADA, 0, "", "", "User") shouldBe "La cantidad debe ser mayor a 0"

        // Ajuste sin motivo
        repository.registrarMovimiento("TEST-01", TipoMovimiento.AJUSTE, 5, "   ", "", "User") shouldBe "El ajuste requiere un motivo"

        // Producto no encontrado
        repository.registrarMovimiento("NO-EXISTE", TipoMovimiento.ENTRADA, 5, "", "", "User") shouldBe "Producto no encontrado o inactivo"

        // Stock insuficiente para salida por venta
        repository.registrarMovimiento("TEST-01", TipoMovimiento.SALIDA_VENTA, 20, "", "", "User") shouldBe "Stock insuficiente (disponible: 10)"
    }

    test("registrarMovimiento actualiza correctamente el stock para ENTRADA, SALIDA y AJUSTE") {
        val fakeProductoDao = FakeProductoDao(listOf(productoTest))
        val fakeMovimientoDao = FakeMovimientoDao()
        val repository = InventarioRepository(fakeProductoDao, fakeMovimientoDao)

        // 1. Entrada de 5 unidades (10 + 5 = 15)
        repository.registrarMovimiento("TEST-01", TipoMovimiento.ENTRADA, 5, "", "", "Admin").shouldBeNull()
        repository.buscar("TEST-01")?.stock shouldBe 15

        // 2. Salida por venta de 3 unidades (15 - 3 = 12)
        repository.registrarMovimiento("TEST-01", TipoMovimiento.SALIDA_VENTA, 3, "", "", "Admin").shouldBeNull()
        repository.buscar("TEST-01")?.stock shouldBe 12

        // 3. Ajuste de stock a 8 unidades directamente
        repository.registrarMovimiento("TEST-01", TipoMovimiento.AJUSTE, 8, "Conteo físico", "Observación", "Admin").shouldBeNull()
        repository.buscar("TEST-01")?.stock shouldBe 8

        // Verificar que los movimientos quedaron registrados
        val historial = repository.movimientosDe("TEST-01").first()
        historial.size shouldBe 3
    }
})
