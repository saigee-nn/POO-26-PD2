# Lógica de PD7

## Cómo se calcula el saldo

1. Se calcula el costo de cada reservación multiplicando el ancho del stand por el largo y por la tarifa por m². El resultado se redondea a dos decimales.
2. Se suman los pagos de esa reservación. Si todavía no tiene abonos, se toma $0. Los pagos se agrupan antes de unirlos con las reservaciones para contar cada costo una sola vez, aunque se haya pagado en varias partes.
3. Se suman los costos y los abonos de todas las reservaciones de la editorial. **Saldo de la editorial = costo total − suma de los abonos**.

## Qué muestra cada listado

| Comando | Qué muestra |
|---|---|
| `editoriales-pagadas` | Editoriales con al menos una reservación y con todas sus reservaciones liquidadas. Se revisa cada reservación por separado. |
| `editoriales-saldos` | El costo total, los abonos y el saldo de cada editorial. Una editorial liquidada aparece con $0 de saldo. Una editorial sin reservaciones aparece con $0 en los tres importes. |

Si una reservación tiene saldo y ya pasó su fecha límite de liquidación, la editorial aparece marcada como **Vencida** en el listado de saldos. El día de la fecha límite todavía cuenta como parte del plazo.

## Ejemplo

La misma editorial tiene dos reservaciones:

| Reservación | Costo del stand | Abonos | Saldo |
|---|---:|---:|---:|
| 60 | 2 m × 5 m × $100/m² = $1,000 | $150 + $350 = $500 | $500 |
| 61 | 3 m × 4 m × $100/m² = $1,200 | $1,200 | $0 |
| **Total de la editorial** | **$2,200** | **$1,700** | **$500** |

La editorial aparece en `editoriales-saldos` con $500 de saldo. Si abona $500 más a la reservación 60 dentro del plazo, el saldo queda en $0 y la editorial aparece también en `editoriales-pagadas`.
