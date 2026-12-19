# Arquitectura MVVM de PizzeriaApp

La app sigue el patrón **Modelo – Vista – ViewModel**. Cada capa solo conoce a la de abajo:

```
 Vista (Compose)  ──acciones──▶  ViewModel  ──llamadas──▶  Repositorio (interfaz)
       ▲                            │                             │
       └──── LiveData (estado) ─────┘◀──── StateFlow (datos) ─────┘
                                                                  ▼
                                    Servicios de negocio ──▶ Fuentes de datos locales
```

## Módulos

| Módulo        | Capa MVVM            | Contenido |
|---------------|----------------------|-----------|
| `:utilidades` | (apoyo)              | Validaciones, formato de precios y fechas, hash de contraseñas, `ErrorNegocio`. |
| `:datos`      | **Modelo**           | Entidades, fuentes de datos, servicios de negocio y repositorios. Kotlin puro, sin Android. |
| `:ui`         | **Vista + ViewModel** | Pantallas con Jetpack Compose y los tres ViewModels. |
| `:app`        | Componentes Android  | `PizzeriaApp`, una Activity por sección, Service, Content Provider, Broadcast Receiver e intents. |

## Modelo (`:datos`)

| Paquete       | Responsabilidad (una por clase) |
|---------------|---------------------------------|
| `modelo`      | Entidades y sus propias reglas: `Cliente` (con preferencias de compra), `Producto` (y subclases), `Pedido` (estados, notas, totales), `ProductoDisponible` (texto de disponibilidad, agotado). `FichaPedido`, `FichaCliente` (datos + historial de pedidos) y `FichaRepartidor`: fotos inmutables que exponen los repositorios (al cambiar un dato se emite una ficha nueva y la UI se redibuja). `Filtros.kt`: `FiltroPedidos` (estado, búsqueda, orden) y `FiltroClientes` (búsqueda, orden). |
| `fuente`      | Datos persistentes; hoy son listas en memoria: `UsuariosEnMemoria`, `ProductosEnMemoria`, `PedidosEnMemoria`, `StockEnMemoria`, `DatosIniciales`. Solo guardan y buscan. |
| `servicio`    | Reglas de negocio: `UsuarioServicio` (registro, edición y eliminación de clientes, inicio de sesión y recuperación de contraseña con código de un solo uso: 6 dígitos, vence en 15 minutos, 3 intentos), `InventarioServicio` (stock por ingredientes), `PedidoServicio` (carrito, confirmación, cancelación), `RepartoServicio`, `ReporteDiario`, `ResumenPedido`, `Notificador` (textos de las notificaciones), `ExportacionPedidos` (columnas y CSV que se comparten con otras apps). `ServiciosPizzeria` los arma juntos. |
| `repositorio` | Intermediarios entre los datos y el ViewModel (y los componentes Android). **Interfaces** `SesionRepositorio` (usuario con sesión, iniciar/cerrar sesión, recuperar contraseña), `ClienteRepositorio` (registrar, actualizar, eliminar, fichas con historial), `ProductoRepositorio`, `PedidoRepositorio` (realizar, actualizar estado, entregar, cancelar), `RepartidorRepositorio`; implementaciones locales en `RepositoriosLocales.kt`; `AccesoDatos` ejecuta las operaciones fuera del hilo principal, de a una, y avisa los cambios; `ContenedorRepositorios` crea todo y entrega las interfaces. |

## ViewModel (`:ui`)

| ViewModel            | Pantallas         | Responsabilidad |
|----------------------|-------------------|-----------------|
| `SesionViewModel`    | Acceso (Login)    | Inicio de sesión (éxito, intento fallido con mensaje y sugerencia de recuperar tras 3 intentos) y recuperación de contraseña en dos pasos con "correo simulado". |
| `MisPedidosViewModel`| Mis pedidos       | Portal del cliente: sus pedidos en curso (con su avance), su historial y la promoción vigente. |
| `MainViewModel`      | Inicio            | Carga los datos y mantiene el `ResumenSistema` (clientes, pedidos, último cliente); botón "Generar resumen"; promoción vigente. |
| `RegistroViewModel`  | Clientes, Nuevo pedido | Gestión de clientes (registrar, editar, eliminar, buscar, ordenar, ver historial) y formulario de pedido con validación en tiempo real (`FormularioPedido.validar`). |
| `PedidosViewModel`   | Pedidos           | Listado de pedidos con filtro por estado, búsqueda y orden; actualizar (siguiente etapa), cancelar y destacar un pedido (enlace o notificación). |
| `SeguimientoViewModel` | Repartidores    | Disponibilidad de cada repartidor, pedidos en camino y registro de entregas. |
| `ConsultaViewModel`  | Productos         | Catálogo con disponibilidad y filtro por categoría. |

Todos heredan de `ViewModelConProgreso`, que concentra lo común: mensaje de progreso ("Cargando datos...", etc.), avisos de una sola vez para el Snackbar y conversión de los errores de negocio en avisos.

## Vista (`:ui`)

Cada pantalla tiene dos funciones:

- `RutaX(viewModel)`: observa el `LiveData` del ViewModel y le pasa las acciones. No tiene lógica.
- `PantallaX(datos, callbacks)`: solo dibuja lo que recibe. Se puede previsualizar y probar sin ViewModel.

`MarcoPantalla` es la estructura común (barra superior con menú, indicador de progreso, Snackbar de avisos y botón flotante). La vista no navega: avisa `onNavegar(Pantalla)` y la Activity decide.

### Diseño (Material 3)

- Acceso: logotipo, tarjeta de inicio de sesión que cambia con un fundido a "Recuperar contraseña" y "Nueva contraseña" (`AnimatedContent`), errores bajo el formulario.

- Paleta cálida propia en `ui/theme` (rojo tomate primario, naranja secundario, amarillo queso terciario), en claro y oscuro. No se usa color dinámico para mantener la identidad de la marca.
- Pantalla principal: `Image` con el logotipo (`ui/res/drawable/logo_pizzeria.xml`), textos de bienvenida y resumen, y botones a Nuevo pedido, Pedidos, Clientes, Repartidores y Productos.
- Adaptable: con 600dp de ancho o más (tablet, horizontal) la pantalla principal pasa a dos columnas (`BoxWithConstraints`); las listas se limitan a 640dp centradas (`ListaPantalla`).
- Formulario de pedido: `OutlinedTextField` y listas desplegables con error por campo (`isError` + `supportingText`), total calculado al vuelo y botón Confirmar habilitado solo si todo es válido.
- Animaciones (fade in / fade out): transición de fundido entre Activities (`ActividadBase`), aparición escalonada del login (`AparecerConFundido`), tarjetas de pedidos y clientes que aparecen y desaparecen al filtrar, crear o eliminar (`Modifier.animateItem()`), indicador de progreso, mensajes de error y campo de contraseña al pasar a "Editar cliente" (`AnimatedVisibility`). Solo animan la opacidad, así que no recalculan la disposición en cada cuadro.
- Listado de pedidos: `LazyColumn` con búsqueda, chips de estado y orden; cada tarjeta tiene el nombre del cliente (título), el estado (etiqueta de color) y botones para actualizar, cancelar (con confirmación) y compartir.

## Componentes Android (`:app`)

| Componente | Clase | Qué hace |
|------------|-------|----------|
| Activities | `actividades/*Activity` | `LoginActivity` (de arranque: inicio de sesión y recuperación de contraseña), `MainActivity` (principal del personal), `MisPedidosActivity` (portal del cliente), `NuevoPedidoActivity` (formulario), `PedidosActivity` (gestión de pedidos), `ClientesActivity`, `RepartidoresActivity` (seguimiento de repartidores) y `ProductosActivity`. `ActividadBase` concentra lo común: exige sesión (las pantallas del personal, que sea un administrador), menú con "Cerrar sesión" y transición de fundido. |
| Intents explícitos | `intents/Navegacion` | Cada `Pantalla` tiene su Activity; los botones y el menú la abren con `Intent(context, XActivity::class.java)`. Al confirmar un pedido se abre `PedidosActivity` con el extra `EXTRA_ID_PEDIDO`. |
| Intents implícitos | `intents/IntentsImplicitos` | Compartir un pedido (`ACTION_SEND` con el comprobante, asunto y email del cliente), exportar los pedidos en CSV y llamar a un repartidor (`ACTION_DIAL`). |
| Intent filter | `AndroidManifest.xml` | `PedidosActivity` acepta `VIEW` + `BROWSABLE` con `pizzeriaapp://pedido/{id}` (enlace externo de confirmación; ver `intents/EnlacePedido`). |
| Service | `componentes/SeguimientoPedidosService` | Servicio en primer plano (tipo `dataSync`) que se inicia cuando un pedido sale en camino: notifica al cliente "va en camino" y "llegó", simula el recorrido y registra la entrega, aunque la app esté en segundo plano. Se detiene solo al no quedar pedidos en camino. |
| Content Provider | `componentes/PedidosProvider` | `content://com.example.pizzeriaapp.pedidos/pedidos[/id][?estado=...]`, solo lectura. Lectura protegida con el permiso propio `LEER_PEDIDOS` (`dangerous`: el usuario lo aprueba) y escritura con `ESCRIBIR_PEDIDOS` (`signature`). La app lo usa para el botón Exportar. |
| Broadcast Receiver | `componentes/ConexionWifiReceiver` | IntentFilter con `CONNECTIVITY_ACTION` y `WIFI_STATE_CHANGED_ACTION`; al conectarse a Wi-Fi sincroniza los pedidos y muestra un Toast, al desconectarse avisa. Se registra en código (`PizzeriaApp`) porque desde Android 8 estos broadcasts no llegan a receivers del manifest. |

Notificaciones (`componentes/Notificaciones`): estado del pedido ("va en camino" y "llegó", desde el Service), promoción especial al cliente al entrar a "Mis pedidos" y el código de recuperación de contraseña (correo simulado).

`PizzeriaApp` une los componentes: registra el receiver, inicia el servicio cuando aparece un pedido en camino y llama a `notifyChange` del provider cuando cambian los pedidos.

### Probar los componentes a mano (con `adb`)

```bash
# Enlace externo de confirmación (intent filter)
adb shell am start -a android.intent.action.VIEW -d "pizzeriaapp://pedido/1"
# Content Provider (adb tiene permiso; muestra todas las columnas)
adb shell content query --uri content://com.example.pizzeriaapp.pedidos/pedidos
# Broadcast Receiver: apagar y encender el Wi-Fi
adb shell svc wifi disable && adb shell svc wifi enable
```

El servicio se ve al pasar un pedido a "En camino" (Pedidos → Marcar listo → Enviar a reparto) y salir de la app: llega la notificación "va en camino" y, 30 segundos después, "llegó".

## SOLID y KISS aplicados

- **S (responsabilidad única):** las fuentes guardan, los servicios aplican reglas, los repositorios exponen datos observables, los ViewModels preparan el estado de cada pantalla y las vistas dibujan. El antiguo `Pizzeria`, que hacía todo, se dividió en estas piezas.
- **O (abierto/cerrado):** para guardar en una base de datos (por ejemplo, Room) basta con otra implementación de los repositorios; ViewModels y vistas no cambian.
- **L (sustitución de Liskov):** los repositorios falsos de las pruebas reemplazan a los reales sin que el ViewModel lo note.
- **I (segregación de interfaces):** tres interfaces pequeñas en vez de una grande. `ConsultaViewModel` solo depende de `ProductoRepositorio`.
- **D (inversión de dependencias):** los ViewModels reciben interfaces en su constructor; `ContenedorRepositorios` decide qué implementación usar.
- **KISS:** inyección de dependencias manual (sin frameworks), listas en memoria, una clase base corta para el progreso y vistas sin estado propio salvo el visual (por ejemplo, si un menú está abierto).

## Pruebas

| Dónde | Qué verifica | Cómo ejecutarlas |
|-------|--------------|------------------|
| `datos/src/test` | Entidades, fuentes y servicios; `RepositoriosLocalesTest`: integración repositorio → servicios → fuentes. | `./gradlew :datos:test` |
| `ui/src/test` | Cada ViewModel con repositorios falsos y `IntegracionViewModelsTest`: los tres ViewModels sobre los repositorios reales (lo que hace uno se ve en los otros). | `./gradlew :ui:testDebugUnitTest` |
| `ui/src/androidTest` | `VistasTest`: las pantallas muestran el estado y reaccionan a sus cambios, y un recorrido completo Vista → ViewModel → Modelo. | `./gradlew :ui:connectedAndroidTest` (con emulador o dispositivo) |
