package com.unp.emprendepiura.domain.validator

/*
 * Archivo: BiometricValidator.kt
 * Proposito: Reglas de negocio y validaciones para registro y login biometrico en EmprendePiura.
 */
object BiometricValidator {

    fun validarDni(dni: String): String? {
        val clean = dni.trim()
        return when {
            clean.isEmpty() -> "Ingresa el DNI del usuario."
            clean.length != 8 || !clean.all { it.isDigit() } ->
                "El DNI debe contener exactamente 8 dígitos numéricos."
            else -> null
        }
    }

    fun validarRegistro(
        dni: String,
        nombre: String,
        telefono: String,
        correo: String,
        contrasena: String,
        esModoEdicion: Boolean,
        aceptoLegal: Boolean = true
    ): String? {
        validarDni(dni)?.let { return it }
        if (nombre.isBlank()) {
            return "El nombre completo es obligatorio."
        }
        val cleanTel = telefono.trim()
        if (cleanTel.isNotEmpty() && (cleanTel.length < 7 || !cleanTel.all { it.isDigit() })) {
            return "Ingresa un número de teléfono válido."
        }
        val cleanMail = correo.trim()
        if (cleanMail.isNotEmpty() && (!cleanMail.contains("@") || !cleanMail.contains("."))) {
            return "Ingresa un correo electrónico válido o déjalo vacío."
        }
        if (!esModoEdicion && contrasena.trim().length < 4) {
            return "La contraseña debe tener al menos 4 caracteres."
        }
        if (esModoEdicion && contrasena.isNotEmpty() && contrasena.trim().length < 4) {
            return "Si deseas cambiar la contraseña, debe tener al menos 4 caracteres."
        }
        if (!esModoEdicion && !aceptoLegal) {
            return "Acepta los Términos de uso y la Política de privacidad para crear tu cuenta."
        }
        return null
    }

    fun mapearError(e: Exception, dni: String): String {
        if (com.unp.emprendepiura.core.network.NetworkErrorMapper.esTimeout(e)) {
            return com.unp.emprendepiura.core.network.NetworkErrorMapper.MENSAJE_TIMEOUT
        }
        if (com.unp.emprendepiura.core.network.NetworkErrorMapper.esErrorDeConexion(e)) {
            return com.unp.emprendepiura.core.network.NetworkErrorMapper.MENSAJE_SIN_INTERNET
        }
        val msg = e.message.orEmpty()
        return when {
            msg.contains("DUPLICATE_DNI") || msg.contains("idx_usuarios_dni_unique") ->
                "Ya existe una cuenta registrada con el DNI ${dni.trim()}."
            msg.contains("DUPLICATE_EMAIL") || msg.contains("usuarios_correo_key") ->
                "El correo electrónico ingresado ya está en uso."
            msg.contains("23505") || msg.contains("duplicate", ignoreCase = true) ->
                "El DNI o correo ya se encuentra registrado."
            else -> "No se pudo completar la operación. Intenta nuevamente."
        }
    }
}
