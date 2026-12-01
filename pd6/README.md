# PD6 · Pagos de reservaciones

- `pagos-mes AAAA-MM` muestra los abonos de todas las editoriales del mes indicado. JDBC filtra desde el primer día de ese mes hasta el primer día del siguiente mes, sin incluir este último.
- `pagos-reserva ID_EDITORIAL ID_RESERVA` muestra los abonos de la reservación si pertenece a la editorial indicada. También presenta el total, lo abonado, el saldo y la fecha límite. Si pasó la fecha límite y queda saldo, la consola lo indica. Se mantiene la regla de PD5 que permite abonar durante el día de la fecha límite.
- Ambos listados ordenan los pagos por fecha e ID. Una reservación válida sin abonos muestra el saldo completo. Los pagos históricos se pueden consultar aunque la reservación no tenga una fecha límite registrada.

## Pagos en el CRUD

| Operación | Implementación |
|---|---|
| Crear | `Controlador` recibe `pagar ID_RESERVA IMPORTE`. `Registros.pagar` valida el abono con el modelo y lo guarda en la misma transacción que actualiza el estado del stand. |
| Leer | `Consultas.pagosDelMes` y `Consultas.pagosDeReserva` usan JDBC y consultas parametrizadas. `Main` abre la conexión a través de `ConexionBD`, `Controlador` interpreta los argumentos y `VistaConsola` presenta los resultados. |
| Actualizar y eliminar | Los abonos guardados se conservan como historial. Los comandos de esta entrega ofrecen alta y consulta de pagos. |

PD6 reutiliza las tablas y relaciones de PD5 sin migración. Cada pago corresponde a una reservación. La editorial del pago se obtiene a través de esa reservación. Los resultados JDBC incluyen el ID del pago, los IDs de la reservación y de la editorial, el importe y la fecha.

## Excepciones de pagos

| Excepción | Método y argumentos que la disparan |
|---|---|
| `IllegalArgumentException` | `Controlador.operar(String[] args)` rechaza una cantidad incorrecta de argumentos, un año fuera del intervalo admitido, IDs no positivos o una reservación que no pertenece a la editorial. `Registros.pagar(reservaId, importe)` rechaza una reservación inexistente o sin plazos registrados. `Pago(importe, fecha)` rechaza un importe no positivo, y `Reserva.registrarPago(importe, fecha)` rechaza un sobrepago o una fecha anterior a la reservación o al último abono. |
| `NumberFormatException` / `DateTimeParseException` | `Controlador.operar(String[] args)` recibe un ID o importe no numérico, o un mes inválido, como `2026-13`. |
| `IllegalStateException` / `ArithmeticException` | `Reserva.registrarPago(importe, fecha)` rechaza un pago cuando venció el plazo. `Pago(importe, fecha)` rechaza un importe con fracciones de centavo. |
| `SQLException` / `IOException` | `ConexionBD.abrir()` informa errores de conexión o una `BD_CLAVE` ausente. `Consultas` y `Registros` propagan errores de JDBC. `Inicializacion.preparar(conexion)` puede fallar si un script SQL está ausente o no se puede leer. |

`Main` informa el error y ejecuta `rollback` si falla la transacción antes del `commit`.

## Prueba desde consola

Compila y configura el controlador JDBC y `BD_CLAVE` como en [PD5](../pd5/README.md#ejecución), ejecutando esos pasos desde `pd6`. Usa IDs libres en la base de prueba.

```powershell
java -cp $cp filey.Main
java -cp $cp filey.Main editorial 60 "Editorial de prueba PD6"
java -cp $cp filey.Main stand 60 2 5 100
$vence = (Get-Date).AddDays(3).ToString('yyyy-MM-dd')
$limite = (Get-Date).AddDays(10).ToString('yyyy-MM-dd')
java -cp $cp filey.Main reservar 60 60 60 $vence $limite
java -cp $cp filey.Main pagar 60 150
java -cp $cp filey.Main pagar 60 350
java -cp $cp filey.Main pagos-mes (Get-Date -Format 'yyyy-MM')
java -cp $cp filey.Main pagos-reserva 60 60
java -cp $cp filey.Main pagar 60 500
java -cp $cp filey.Main pagos-reserva 60 60
```

Con los primeros dos abonos, el reporte de la reservación muestra un total de $1,000, $500 abonados y $500 de saldo. Con el tercero aparece como liquidada.

## Diagrama de clases

```mermaid
classDiagram
    Main ..> ConexionBD : abre la conexión
    Main ..> Inicializacion : prepara las tablas
    Main ..> Controlador : ejecuta el comando
    Controlador --> Registros : escribe
    Controlador --> Consultas : lee
    Controlador --> VistaConsola : presenta
    Consultas ..> PagoRegistrado
    Consultas ..> ResumenPagos
    ResumenPagos --> "0..*" PagoRegistrado
    Registros ..> Reserva : carga y valida
    Reserva --> "0..*" Pago : registra
    class ConexionBD {
        abrir() Connection
    }
    class Consultas {
        stands() List
        editoriales() List
        reservas() List
        pagosDelMes(YearMonth mes) List
        pagosDeReserva(int editorialId, int reservaId) Optional
    }
    class Registros {
        pagar(int reservaId, BigDecimal importe)
    }
    class Reserva {
        registrarPago(BigDecimal importe, LocalDate fecha)
    }
    class VistaConsola {
        mostrarPagos(String titulo, List pagos)
        mostrarResumenPagos(int editorialId, int reservaId, ResumenPagos resumen, LocalDate hoy)
    }
```

## Diagrama entidad-relación

```mermaid
erDiagram
    STAND ||--o{ RESERVA : recibe
    EDITORIAL ||--o{ RESERVA : solicita
    RESERVA ||--o{ PAGO : recibe
    STAND {
        int id PK
        numeric ancho
        numeric largo
        numeric precio_por_metro
        text estado
    }
    EDITORIAL {
        int id PK
        text nombre
    }
    RESERVA {
        int id PK
        int stand_id FK
        int editorial_id FK
        date fecha
        date vencimiento
        date limite_liquidacion
    }
    PAGO {
        bigint id PK
        int reserva_id FK
        numeric importe
        date fecha
    }
```
