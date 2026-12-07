package app.kaiju.inventory

import app.kaiju.inventory.model.TipoMovimiento
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.shouldBe

class TipoMovimientoSpec : FunSpec({

    test("esSalida identifica correctamente salidas por venta y por consumo") {
        TipoMovimiento.esSalida(TipoMovimiento.SALIDA_VENTA).shouldBeTrue()
        TipoMovimiento.esSalida(TipoMovimiento.SALIDA_CONSUMO).shouldBeTrue()

        TipoMovimiento.esSalida(TipoMovimiento.ENTRADA).shouldBeFalse()
        TipoMovimiento.esSalida(TipoMovimiento.AJUSTE).shouldBeFalse()
        TipoMovimiento.esSalida("OTRO").shouldBeFalse()
    }

    test("etiqueta devuelve la representación legible para cada tipo de movimiento") {
        TipoMovimiento.etiqueta(TipoMovimiento.ENTRADA) shouldBe "Entrada"
        TipoMovimiento.etiqueta(TipoMovimiento.SALIDA_VENTA) shouldBe "Salida por venta"
        TipoMovimiento.etiqueta(TipoMovimiento.SALIDA_CONSUMO) shouldBe "Salida por consumo"
        TipoMovimiento.etiqueta(TipoMovimiento.AJUSTE) shouldBe "Ajuste"
        TipoMovimiento.etiqueta("DESCONOCIDO") shouldBe "DESCONOCIDO"
    }

    test("todos incluye los cuatro tipos de movimientos válidos") {
        TipoMovimiento.todos shouldBe listOf(
            TipoMovimiento.ENTRADA,
            TipoMovimiento.SALIDA_VENTA,
            TipoMovimiento.SALIDA_CONSUMO,
            TipoMovimiento.AJUSTE
        )
    }
})
