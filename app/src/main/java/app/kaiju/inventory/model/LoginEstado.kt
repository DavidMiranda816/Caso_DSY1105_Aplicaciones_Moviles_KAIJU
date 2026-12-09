package app.kaiju.inventory.model

data class LoginEstado (
    val correo: String = "",
    val contrasena: String = "",
    val inicioCompletado: Boolean = false
)

data class ErrorLogin(
    val errorCorreo: String? = null,
    val errorContrasena: String? = null,
    val mensajeError: String? = null
)