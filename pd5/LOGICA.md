# Cómo funciona la PD5

PD4 ya permitía crear y consultar editoriales, stands y reservaciones. En PD5 se agregaron la **edición** y la **eliminación** de esas tres entidades para completar su CRUD.

## Del comando al cambio en la base

1. `Controlador` lee el comando, valida la cantidad de argumentos y convierte los datos al tipo que corresponde. Por ejemplo, convierte el ID a entero y las fechas de una reservación a `LocalDate`.
2. `Registros` verifica que el registro exista y que el cambio sea compatible con su estado, sus relaciones o sus pagos. Si pasa las validaciones, ejecuta el `UPDATE` o el `DELETE` mediante JDBC. `ConexionBD` se encarga de abrir la conexión.
3. `Main` confirma la transacción. Después, `Consultas` lee las listas actualizadas y `VistaConsola` las imprime. Si la operación falla antes de confirmarse, `Main` revierte la transacción.

## Qué se puede editar o eliminar

| Entidad | Edición | Eliminación |
|---|---|---|
| Editorial | `editar-editorial ID NOMBRE` cambia el nombre. | `eliminar-editorial ID` elimina la editorial si ninguna reservación hace referencia a ella. |
| Stand | `editar-stand ID ANCHO LARGO TARIFA` cambia las dimensiones y la tarifa cuando el stand está disponible y sin reservaciones. | `eliminar-stand ID` exige que el stand esté disponible y que ninguna reservación lo use. |
| Reservación | `editar-reserva ID VENCIMIENTO LIMITE` cambia los plazos si aún no hay pagos. El vencimiento debe estar entre la fecha de creación y el límite de liquidación. | `eliminar-reserva ID` exige que la reservación no tenga abonos y que sea la única del stand, el cual debe estar en estado reservado. |

## Ejemplo al eliminar una reservación

Supongamos que el stand 50 está reservado y su única reservación es la 50. Si todavía no recibió abonos, `eliminar-reserva 50` borra esa reservación y cambia el stand a **DISPONIBLE**. Los dos cambios se guardan juntos. Si falla la actualización del stand, también se revierte la eliminación. Si la reservación ya tiene un abono, se rechaza la operación.
