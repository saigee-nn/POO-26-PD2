# Cómo funciona la PD6

PD5 ya registraba abonos por reservación. PD6 agregó dos formas de consultar ese historial desde la consola.

```powershell
java -cp $cp filey.Main pagos-mes 2026-12
java -cp $cp filey.Main pagos-reserva 60 60
```

## Del comando al listado

1. `Controlador` identifica la consulta y valida sus argumentos. Para el primer comando recibe un mes en formato `AAAA-MM`. Para el segundo recibe primero el ID de la editorial y después el de la reservación.
2. `Consultas` usa JDBC para obtener los pagos de PostgreSQL. Coloca las fechas o los IDs en una consulta parametrizada y ordena los abonos por fecha e ID.
3. `VistaConsola` muestra la fecha, los IDs y el importe de cada pago. Para una reservación específica muestra además el costo total, los abonos acumulados, el saldo y la fecha límite si está registrada.

## Cómo se hacen las consultas

- **`pagos-mes`.** Busca por la fecha del pago. Para diciembre de 2026 toma los pagos desde el 1 de diciembre, incluido, hasta el 1 de enero de 2027, excluido. Así incluye el último día de diciembre y funciona igual con meses de distinta duración.
- **`pagos-reserva`.** Busca una reservación que coincida con ambos IDs. Si la reservación pertenece a otra editorial, se muestra un error. Si la combinación es válida y aún no tiene abonos, se muestra la reservación con el saldo completo.

## Cómo se calcula el saldo de la reservación

El costo total se obtiene multiplicando **ancho × largo × tarifa por m²** y redondeando a centavos. Luego se suman los importes de los abonos y se restan del costo total.

| Costo total | Abonos acumulados | Saldo |
|---:|---:|---:|
| $1,000 | $150 + $350 = $500 | $500 |
| $1,000 | $150 + $350 + $500 = $1,000 | $0 |

Después de los primeros dos abonos, `pagos-reserva` muestra $500 de saldo. Si pasa la fecha límite y quedan esos $500, la consola indica que el plazo venció con saldo pendiente. Si se registra el tercer abono dentro del plazo, el siguiente listado muestra la reservación como **liquidada**.
