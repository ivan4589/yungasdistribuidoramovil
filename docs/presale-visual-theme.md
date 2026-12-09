# Paleta de preventas

La rama master disponible no contiene la pantalla independiente Control de Entregas ni la nueva búsqueda compacta de las capturas. Este cambio no reemplaza dichas funcionalidades: añade PresaleTheme y corrige las tres pantallas disponibles.

Para integrar una versión local más reciente, conservar el contenido de las pantallas nuevas al resolver conflictos y envolver cada destino de preventas, incluida la pantalla independiente de entregas, con PresaleTheme { ... }. Sustituir colores fijos de bajo contraste por PresaleColors o los roles MaterialTheme.colorScheme correspondientes. Usar Success, Warning y Error para estados y sus contenedores, Action para importes y acciones, SecondaryText para etiquetas, Header para barras. No modificar estados, precios, DTO ni permisos.

Validar compilación, prueba de contraste y capturas en dispositivo. El tema actual de master es exclusivamente oscuro; no se habilita un tema claro nuevo.
