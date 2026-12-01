package filey;

import java.time.LocalDate;
import java.util.List;

final class VistaConsola {
    void mostrar(String titulo, List<?> filas) {
        System.out.println("\n" + titulo);
        filas.forEach(System.out::println);
    }

    void mostrarPagos(String titulo, List<Consultas.PagoRegistrado> pagos) {
        System.out.println("\n" + titulo);
        if (pagos.isEmpty()) System.out.println("Sin pagos registrados.");
        for (var pago : pagos) {
            System.out.printf("%s | Pago %d | Editorial %d | Reservación %d | $%s%n",
                    pago.fecha(), pago.id(), pago.editorialId(), pago.reservaId(), pago.importe());
        }
    }

    void mostrarResumenPagos(int editorialId, int reservaId, Consultas.ResumenPagos resumen, LocalDate hoy) {
        mostrarPagos("Pagos de la reservación " + reservaId + " (editorial " + editorialId + ")", resumen.pagos());
        var abonado = resumen.abonado();
        var saldo = resumen.total().subtract(abonado);
        System.out.printf("Total: $%s | Abonado: $%s | Saldo: $%s%n", resumen.total(), abonado, saldo);
        if (resumen.limite() != null) {
            System.out.println("Fecha límite: " + resumen.limite());
        }
        if (saldo.signum() <= 0) {
            System.out.println("Liquidada.");
        } else if (resumen.limite() == null) {
            System.out.println("Pendiente sin fecha límite registrada.");
        } else if (hoy.isAfter(resumen.limite())) {
            System.out.println("Fecha límite vencida con saldo pendiente.");
        } else {
            System.out.println("Pendiente de liquidar.");
        }
    }

    void mostrarSaldosEditoriales(boolean pendientes, List<Consultas.ResumenEditorial> editoriales) {
        System.out.println(pendientes ? "\nEditoriales con pagos pendientes" : "\nEditoriales con pagos cumplidos");
        if (editoriales.isEmpty()) System.out.println("Sin editoriales en esta lista.");
        for (var editorial : editoriales) {
            System.out.printf("%s [%d] | Total: $%s | Abonado: $%s | Saldo: $%s%s%n",
                    editorial.nombre(), editorial.id(), editorial.total(), editorial.abonado(), editorial.saldo(),
                    editorial.vencida() ? " | Vencida" : "");
        }
    }
}
