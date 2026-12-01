# PD7 · Pagos por editorial

La práctica pide dos listados:

```powershell
java -cp $cp filey.Main editoriales-pagadas
java -cp $cp filey.Main editoriales-saldos
```

| Lista | Criterio |
|---|---|
| Pagos cumplidos | La editorial tiene reservaciones y todas están liquidadas. |
| Saldo de cada editorial | Incluye a todas las editoriales, también a las que liquidaron sus reservaciones y a las que aún no tienen ninguna. |

Cada lista muestra una fila por editorial, con su nombre, ID, total, abonos y saldo. Si alguna reservación con saldo ya pasó su fecha límite, se muestra **Vencida**. El comando `editoriales-pendientes` está disponible para consultar solo las editoriales que todavía deben alguna reservación.

## Cálculo del saldo

1. Multiplicar ancho × largo × tarifa por m² y redondear el costo de cada reservación a centavos.
2. Sumar los pagos de cada reservación. Si no tiene pagos, el abono es $0.
3. Sumar los costos y los abonos por editorial. El listado general muestra **saldo = costo total − suma de los abonos**.
4. Para el listado de pagos cumplidos se comprueba el saldo de cada reservación. Una editorial entra en esa lista cuando ha liquidado todas sus reservaciones.

| Reservación de la misma editorial | Total | Abonos | Saldo |
|---|---:|---:|---:|
| 60 | $1,000 | $150 + $350 | $500 |
| 61 | $1,200 | $1,200 | $0 |
| **Editorial** | **$2,200** | **$1,700** | **$500** |

Esta editorial aparece en el listado general con saldo de $500. Al abonar $500 a la reservación 60, su saldo baja a $0 y aparece también en pagos cumplidos.

## Cambios en el código

`Controlador` selecciona la lista a partir del comando. `Consultas.editorialesPorSaldo` lee los datos con JDBC, agrupa primero los abonos por reservación y luego las reservaciones por editorial. Así, varios abonos de una misma reservación no multiplican su costo. `VistaConsola` imprime la lista y señala las editoriales vencidas.

Las dos operaciones son de lectura. Se usa el mismo [diagrama entidad-relación de PD6](../pd6/README.md#diagrama-entidad-relación).

```mermaid
classDiagram
    Main ..> ConexionBD
    Main ..> Controlador
    Controlador --> Consultas
    Controlador --> VistaConsola
    Consultas ..> ResumenEditorial
    VistaConsola ..> ResumenEditorial
    class Consultas {
        editorialesPorSaldo(ListaEditoriales lista, LocalDate hoy) List
    }
    class VistaConsola {
        mostrarSaldosEditoriales(ListaEditoriales lista, List editoriales)
    }
```

Los comandos no reciben argumentos. Si se agrega uno, `Controlador.operar(String[] args)` lanza `IllegalArgumentException`. Si falla la lectura, `Consultas.editorialesPorSaldo` propaga `SQLException` y `Main` informa el error.

## Prueba desde consola

Compila desde `pd7` con la [configuración JDBC de PD5](../pd5/README.md#ejecución). Usa IDs libres en la base de prueba.

```powershell
java -cp $cp filey.Main editorial 70 "Editorial de prueba PD7"
java -cp $cp filey.Main stand 70 2 5 100
java -cp $cp filey.Main stand 71 3 4 100
$vence = (Get-Date).AddDays(3).ToString('yyyy-MM-dd')
$limite = (Get-Date).AddDays(10).ToString('yyyy-MM-dd')
java -cp $cp filey.Main reservar 70 70 70 $vence $limite
java -cp $cp filey.Main reservar 71 71 70 $vence $limite
java -cp $cp filey.Main pagar 70 150
java -cp $cp filey.Main pagar 70 350
java -cp $cp filey.Main pagar 71 1200
java -cp $cp filey.Main editoriales-saldos
java -cp $cp filey.Main pagar 70 500
java -cp $cp filey.Main editoriales-saldos
java -cp $cp filey.Main editoriales-pagadas
```
