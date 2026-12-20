package com.veyrion.nexcut.account

data class AccountUser(
    val id: String,
    val name: String,
    val email: String,
    val acceptedTermsAt: String,
    val createdAt: String,
)

const val NEXCUT_TERMS_TEXT = """TÉRMINOS Y CONDICIONES — CUENTA NEXCUT

1. Cuenta de usuario
Para acceder al editor de NEXCUT es necesario crear una cuenta con tu nombre, un correo electrónico válido y una contraseña segura.

2. Privacidad y almacenamiento local
Tu cuenta, tus proyectos y tu sesión se almacenan localmente en tu dispositivo. NEXCUT no envía tus datos ni tus contraseñas a servidores externos.

3. Seguridad
Las contraseñas se protegen mediante hash criptográfico en el dispositivo. Es responsabilidad del usuario mantener la confidencialidad de sus credenciales.

4. Propiedad y licencia
NEXCUT es desarrollado bajo la identidad de VEYRION (Copyright © 2026 VEYRION)."""
