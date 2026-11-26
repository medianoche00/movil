package com.unp.emprendepiura.features.legal

/*
 * Archivo: LegalDocumentsContent.kt
 * Proposito: Contenido centralizado y claro de Politica de Privacidad, Terminos de Uso
 *            y Datos y Cumplimiento para EmprendePiura (Piura / UNP, Ley N.° 29733).
 */
enum class LegalDocumentType(
    val etiquetaTab: String,
    val titulo: String,
    val subtitulo: String,
    val resumenFila: String
) {
    PRIVACIDAD(
        etiquetaTab = "Privacidad",
        titulo = "Política de privacidad",
        subtitulo = "Cómo cuidamos y protegemos tu información personal",
        resumenFila = "Cómo cuidamos tu DNI, rostro y datos personales"
    ),
    TERMINOS(
        etiquetaTab = "Términos",
        titulo = "Términos de uso",
        subtitulo = "Condiciones claras para comprar y vender en EmprendePiura",
        resumenFila = "Reglas de compra, venta, entregas y convivencia"
    ),
    DATOS(
        etiquetaTab = "Cumplimiento",
        titulo = "Datos y cumplimiento",
        subtitulo = "Transparencia, seguridad y tus derechos en Perú",
        resumenFila = "Ley N.° 29733, biometría opcional y tus derechos"
    )
}

data class LegalSection(
    val titulo: String,
    val cuerpo: String
)

object LegalDocumentsContent {

    const val FECHA_ACTUALIZACION = "Actualizado: Noviembre 2026"

    fun seccionesPara(tipo: LegalDocumentType): List<LegalSection> = when (tipo) {
        LegalDocumentType.PRIVACIDAD -> listOf(
            LegalSection(
                titulo = "1. Datos que recopilamos",
                cuerpo = "Al crear una cuenta solicitamos únicamente tu DNI (8 dígitos), nombre completo, celular, zona en Piura/UNP y contraseña. Si abres un emprendimiento, guardamos los datos públicos de tu tienda y tus productos."
            ),
            LegalSection(
                titulo = "2. Uso de tu información",
                cuerpo = "Usamos tus datos únicamente para validar tu acceso, conectar compradores con emprendedores locales, coordinar entregas seguras y mostrar el historial de tus pedidos."
            ),
            LegalSection(
                titulo = "3. Huella y reconocimiento facial opcionales",
                cuerpo = "Registrar tu huella dactilar o reconocimiento facial es 100% voluntario. Puedes crear y usar tu cuenta únicamente con contraseña y activar o actualizar el acceso rápido cuando desees desde Mi Perfil."
            ),
            LegalSection(
                titulo = "4. Privacidad entre usuarios",
                cuerpo = "Tu número de DNI nunca es visible para otros compradores ni emprendedores. Al bloquear a un contacto, se detienen los mensajes y los pedidos entre ambas cuentas."
            )
        )

        LegalDocumentType.TERMINOS -> listOf(
            LegalSection(
                titulo = "1. Naturaleza de la plataforma",
                cuerpo = "EmprendePiura es un marketplace local orientado a Piura y la comunidad de la Universidad Nacional de Piura. Cada emprendedor aprobado es responsable de la calidad, stock, precio y entrega de sus productos."
            ),
            LegalSection(
                titulo = "2. Pedidos y entrega con PIN dinámico",
                cuerpo = "Cuando un pedido pasa a En Camino, se activa un PIN dinámico de 6 dígitos que se dicta al emprendedor solo al recibir el producto en mano. Si un pedido se rechaza o cancela, el stock se restaura automáticamente."
            ),
            LegalSection(
                titulo = "3. Pagos locales y comprobantes",
                cuerpo = "Los pagos pueden coordinarse por Yape/Plin (adjuntando comprobante visible en el historial) o efectivo contraentrega en el punto acordado."
            ),
            LegalSection(
                titulo = "4. Convivencia y moderación",
                cuerpo = "No está permitida la suplantación de identidad, el spam ni la publicación de productos prohibidos. Administración puede rechazar tiendas o deshabilitar cuentas que incumplan estas reglas."
            )
        )

        LegalDocumentType.DATOS -> listOf(
            LegalSection(
                titulo = "1. Marco legal en Perú",
                cuerpo = "El tratamiento de datos personales sigue los principios de consentimiento, finalidad y seguridad establecidos en la Ley N.° 29733 (Ley de Protección de Datos Personales del Perú) y su reglamento."
            ),
            LegalSection(
                titulo = "2. Medidas de protección",
                cuerpo = "Las contraseñas se guardan cifradas, las pantallas de acceso inician siempre vacías sin precargar cuentas ajenas y el historial conserva fechas y horas exactas de cada pedido."
            ),
            LegalSection(
                titulo = "3. Tus derechos sobre tus datos",
                cuerpo = "Puedes consultar y actualizar tus datos desde Mi Perfil, retirar una solicitud de emprendimiento pendiente o solicitar la desactivación o eliminación definitiva de tu cuenta."
            ),
            LegalSection(
                titulo = "4. Canal de atención",
                cuerpo = "Para consultas sobre privacidad, reclamos o solicitudes relacionadas con tus datos personales, escríbenos a soporte@emprendepiura.pe indicando tu nombre y correo registrado."
            )
        )
    }
}
