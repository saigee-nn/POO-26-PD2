package filey;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;

final class Consultas {
    enum ListaEditoriales { PAGADAS, PENDIENTES, SALDOS }

    record PagoRegistrado(long id, int reservaId, int editorialId, BigDecimal importe, LocalDate fecha) {}

    record ResumenEditorial(int id, String nombre, BigDecimal total, BigDecimal abonado,
                            BigDecimal saldo, boolean vencida) {}

    record ResumenPagos(BigDecimal total, LocalDate limite, List<PagoRegistrado> pagos) {
        BigDecimal abonado() {
            return pagos.stream().map(PagoRegistrado::importe).reduce(new BigDecimal("0.00"), BigDecimal::add);
        }
    }

    private final Connection conexion;

    Consultas(Connection conexion) {
        this.conexion = conexion;
    }

    List<Stand> stands() throws SQLException {
        List<Stand> lista = new ArrayList<>();
        String sql = "SELECT id, ancho, largo, precio_por_metro, estado FROM pd4.stand ORDER BY id";
        try (PreparedStatement consulta = conexion.prepareStatement(sql);
             ResultSet r = consulta.executeQuery()) {
            while (r.next()) {
                lista.add(new Stand(r.getInt(1), r.getBigDecimal(2), r.getBigDecimal(3), r.getBigDecimal(4), r.getString(5)));
            }
        }
        return lista;
    }

    List<Editorial> editoriales() throws SQLException {
        List<Editorial> lista = new ArrayList<>();
        String sql = "SELECT id, nombre FROM pd4.editorial ORDER BY id";
        try (PreparedStatement consulta = conexion.prepareStatement(sql);
             ResultSet r = consulta.executeQuery()) {
            while (r.next()) {
                lista.add(new Editorial(r.getInt(1), r.getString(2)));
            }
        }
        return lista;
    }

    List<Reserva> reservas() throws SQLException {
        List<Reserva> lista = new ArrayList<>();
        String sql = "SELECT id, stand_id, editorial_id, fecha FROM pd4.reserva ORDER BY id";
        try (PreparedStatement consulta = conexion.prepareStatement(sql);
             ResultSet r = consulta.executeQuery()) {
            while (r.next()) {
                lista.add(new Reserva(r.getInt(1), r.getInt(2), r.getInt(3), r.getDate(4).toLocalDate()));
            }
        }
        return lista;
    }

    List<PagoRegistrado> pagosDelMes(YearMonth mes) throws SQLException {
        String sql = """
                SELECT p.id, r.id AS reserva_id, r.editorial_id, p.importe, p.fecha
                FROM pd4.pago p JOIN pd4.reserva r ON r.id = p.reserva_id
                WHERE p.fecha >= ? AND p.fecha < ?
                ORDER BY p.fecha, p.id
                """;
        List<PagoRegistrado> pagos = new ArrayList<>();
        try (var consulta = conexion.prepareStatement(sql)) {
            consulta.setObject(1, mes.atDay(1));
            consulta.setObject(2, mes.plusMonths(1).atDay(1));
            try (var filas = consulta.executeQuery()) {
                while (filas.next()) pagos.add(leerPago(filas));
            }
        }
        return pagos;
    }

    Optional<ResumenPagos> pagosDeReserva(int editorialId, int reservaId) throws SQLException {
        String sql = """
                SELECT p.id, r.id AS reserva_id, r.editorial_id, p.importe, p.fecha,
                       ROUND(s.ancho * s.largo * s.precio_por_metro, 2) AS total,
                       r.limite_liquidacion
                FROM pd4.reserva r
                JOIN pd4.stand s ON s.id = r.stand_id
                LEFT JOIN pd4.pago p ON p.reserva_id = r.id
                WHERE r.editorial_id = ? AND r.id = ?
                ORDER BY p.fecha, p.id
                """;
        try (var consulta = conexion.prepareStatement(sql)) {
            consulta.setInt(1, editorialId);
            consulta.setInt(2, reservaId);
            try (var filas = consulta.executeQuery()) {
                if (!filas.next()) return Optional.empty();
                var total = filas.getBigDecimal("total");
                var limite = filas.getObject("limite_liquidacion", LocalDate.class);
                List<PagoRegistrado> pagos = new ArrayList<>();
                do {
                    if (filas.getObject("id") != null) pagos.add(leerPago(filas));
                } while (filas.next());
                return Optional.of(new ResumenPagos(total, limite, List.copyOf(pagos)));
            }
        }
    }

    List<ResumenEditorial> editorialesPorSaldo(ListaEditoriales lista, LocalDate hoy) throws SQLException {
        String sql = """
                WITH abonos AS (
                    SELECT reserva_id, SUM(importe) AS abonado
                    FROM pd4.pago
                    GROUP BY reserva_id
                ), reservaciones AS (
                    SELECT r.editorial_id, r.limite_liquidacion,
                           ROUND(s.ancho * s.largo * s.precio_por_metro, 2) AS total,
                           COALESCE(a.abonado, 0.00) AS abonado
                    FROM pd4.reserva r
                    JOIN pd4.stand s ON s.id = r.stand_id
                    LEFT JOIN abonos a ON a.reserva_id = r.id
                )
                SELECT e.id, e.nombre, COALESCE(SUM(r.total), 0.00) AS total,
                       COALESCE(SUM(r.abonado), 0.00) AS abonado,
                       SUM(GREATEST(r.total - r.abonado, 0.00)) AS saldo_pendiente,
                       BOOL_OR(r.total > r.abonado AND r.limite_liquidacion IS NOT NULL
                               AND r.limite_liquidacion < ?) AS vencida
                FROM pd4.editorial e
                LEFT JOIN reservaciones r ON r.editorial_id = e.id
                GROUP BY e.id, e.nombre
                HAVING CASE ?
                    WHEN 'PAGADAS' THEN COUNT(r.editorial_id) > 0 AND NOT BOOL_OR(r.total > r.abonado)
                    WHEN 'PENDIENTES' THEN BOOL_OR(r.total > r.abonado)
                    WHEN 'SALDOS' THEN TRUE
                END
                ORDER BY e.nombre, e.id
                """;
        List<ResumenEditorial> editoriales = new ArrayList<>();
        try (var consulta = conexion.prepareStatement(sql)) {
            consulta.setObject(1, hoy);
            consulta.setString(2, lista.name());
            try (var filas = consulta.executeQuery()) {
                while (filas.next()) {
                    var total = filas.getBigDecimal("total");
                    var abonado = filas.getBigDecimal("abonado");
                    var saldo = lista == ListaEditoriales.SALDOS
                            ? total.subtract(abonado) : filas.getBigDecimal("saldo_pendiente");
                    editoriales.add(new ResumenEditorial(filas.getInt("id"), filas.getString("nombre"),
                            total, abonado, saldo, filas.getBoolean("vencida")));
                }
            }
        }
        return editoriales;
    }

    private static PagoRegistrado leerPago(ResultSet fila) throws SQLException {
        return new PagoRegistrado(fila.getLong("id"), fila.getInt("reserva_id"),
                fila.getInt("editorial_id"), fila.getBigDecimal("importe"), fila.getObject("fecha", LocalDate.class));
    }
}
