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
| `:app`        | (arranque)           | `PizzeriaApp` (crea los repositorios) y `MainActivity` (crea los ViewModels). |

## Modelo (`:datos`)

| Paquete       | Responsabilidad (una por clase) |
|---------------|---------------------------------|
| `modelo`      | Entidades y sus propias reglas: `Cliente`, `Producto` (y subclases), `Pedido` (estados, notas, totales), `ProductoDisponible` (texto de disponibilidad, agotado). |
| `fuente`      | Datos persistentes; hoy son listas en memoria: `UsuariosEnMemoria`, `ProductosEnMemoria`, `PedidosEnMemoria`, `StockEnMemoria`, `DatosIniciales`. Solo guardan y buscan. |
| `servicio`    | Reglas de negocio: `UsuarioServicio` (registro e inicio de sesión), `InventarioServicio` (stock por ingredientes), `PedidoServicio` (carrito, confirmación, cancelación), `RepartoServicio`, `ReporteDiario`, `ResumenPedido`. `ServiciosPizzeria` los arma juntos. |
| `repositorio` | Intermediarios entre los datos y el ViewModel. **Interfaces** `ClienteRepositorio`, `ProductoRepositorio`, `PedidoRepositorio`; implementaciones locales en `RepositoriosLocales.kt`; `AccesoDatos` ejecuta las operaciones fuera del hilo principal, de a una, y avisa los cambios; `ContenedorRepositorios` crea todo y entrega las interfaces. |

## ViewModel (`:ui`)

| ViewModel            | Pantallas         | Responsabilidad |
|----------------------|-------------------|-----------------|
| `MainViewModel`      | Inicio            | Carga los datos y mantiene el `ResumenSistema` (clientes, pedidos, último cliente); botón "Generar resumen"; promoción vigente. |
| `RegistroViewModel`  | Clientes, Pedidos | Estado del formulario de cliente, registro y advertencias; cliente elegido para el pedido, catálogo para pedir y pedidos realizados. |
| `ConsultaViewModel`  | Productos         | Catálogo con disponibilidad y filtro por categoría. |

Los tres heredan de `ViewModelConProgreso`, que concentra lo común: mensaje de progreso ("Cargando datos...", etc.), avisos de una sola vez para el Snackbar y conversión de los errores de negocio en avisos.

## Vista (`:ui`)

Cada pantalla tiene dos funciones:

- `RutaX(viewModel)`: observa el `LiveData` del ViewModel y le pasa las acciones. No tiene lógica.
- `PantallaX(datos, callbacks)`: solo dibuja lo que recibe. Se puede previsualizar y probar sin ViewModel.

`AppPizzeria` contiene la barra superior, la navegación (estado de la vista guardado con `rememberSaveable`), el indicador de progreso y los avisos de los tres ViewModels.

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
