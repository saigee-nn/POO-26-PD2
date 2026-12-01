# Cómo funciona la PD7

La PD7 usa las reservaciones y los abonos registrados en el ejercicio anterior. Desde la consola se pueden consultar las editoriales que ya liquidaron sus reservaciones y el saldo de cada editorial.

## Del comando al listado

```powershell
java -cp $cp filey.Main editoriales-pagadas
java -cp $cp filey.Main editoriales-saldos
```

1. **`Main`** abre la conexión con PostgreSQL mediante `ConexionBD` y entrega el comando al controlador.
2. **`Controlador`** valida que el comando no lleve argumentos adicionales, identifica el listado y pasa la fecha actual para comprobar los vencimientos.
3. **`Consultas.editorialesPorSaldo`** usa JDBC para leer las editoriales, sus reservaciones, el costo de los stands y los abonos registrados. Devuelve un resumen por editorial.
4. **`VistaConsola`** imprime el nombre, el ID, el total, lo abonado y el saldo. Si la consulta no devuelve filas, informa que la lista está vacía.

Cada vez que se ejecuta un listado, el saldo se calcula a partir de los datos que hay en la base en ese momento. Por eso el siguiente listado ya refleja un abono nuevo.

## Cómo se calcula el saldo

1. **Costo por reservación.** Se multiplica el ancho del stand por su largo y por la tarifa por metro cuadrado. El costo de cada reservación se redondea a centavos.
2. **Abonos por reservación.** Se suman los pagos registrados con el mismo ID de reservación. Si todavía no hay pagos, se toma $0. Agruparlos primero permite contar el costo una vez aunque la reservación tenga varios abonos.
3. **Saldo por editorial.** Se suman los costos de todas sus reservaciones y, por separado, todos sus abonos. El listado general muestra **saldo = costo total − suma de los abonos**.

## Qué editoriales aparecen

| Comando | Criterio |
|---|---|
| `editoriales-pagadas` | La editorial tiene al menos una reservación y el importe abonado cubre el costo de cada una. |
| `editoriales-saldos` | Aparecen todas las editoriales. Si una editorial aún no tiene reservaciones, se muestran $0 de costo, abonos y saldo. |

Se agrega la marca **Vencida** cuando alguna reservación tiene un importe por pagar y la fecha actual es posterior a su fecha límite de liquidación. El día de la fecha límite todavía cuenta como parte del plazo.

## Ejemplo con dos reservaciones

| Reservación | Costo del stand | Abonos registrados | Saldo |
|---|---:|---:|---:|
| 60 | 2 m × 5 m × $100/m² = $1,000 | $150 + $350 = $500 | $500 |
| 61 | 3 m × 4 m × $100/m² = $1,200 | $1,200 | $0 |
| **Total de la editorial** | **$2,200** | **$1,700** | **$500** |

En este punto, `editoriales-saldos` muestra **$2,200 − $1,700 = $500**. La editorial todavía tiene pendiente la reservación 60. Si registra otro abono de $500 para esa reservación dentro del plazo, el listado general muestra **$0 de saldo** y la editorial aparece también en `editoriales-pagadas`.
