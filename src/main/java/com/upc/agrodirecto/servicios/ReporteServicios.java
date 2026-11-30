package com.upc.agrodirecto.servicios;

import com.upc.agrodirecto.entidades.Calificacion;
import com.upc.agrodirecto.entidades.Carga;
import com.upc.agrodirecto.entidades.Lote;
import com.upc.agrodirecto.repository.CalificacionRepositorio;
import com.upc.agrodirecto.repository.CargaRepositorio;
import com.upc.agrodirecto.repository.LoteRepositorio;
import com.upc.agrodirecto.repository.UsuarioRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.*;

@Service
public class ReporteServicios {
    private final LoteRepositorio loteRepositorio;
    private final CargaRepositorio cargaRepositorio;
    private final CalificacionRepositorio calificacionRepositorio;
    private final UsuarioRepositorio usuarioRepositorio;

    public ReporteServicios(LoteRepositorio loteRepositorio, CargaRepositorio cargaRepositorio,
                            CalificacionRepositorio calificacionRepositorio, UsuarioRepositorio usuarioRepositorio) {
        this.loteRepositorio = loteRepositorio;
        this.cargaRepositorio = cargaRepositorio;
        this.calificacionRepositorio = calificacionRepositorio;
        this.usuarioRepositorio = usuarioRepositorio;
    }

    private YearMonth parseMes(String mes) {
        if (mes == null || mes.isBlank()) return YearMonth.now();
        try { return YearMonth.parse(mes); }
        catch (Exception ex) { throw new IllegalArgumentException("El parámetro mes debe tener formato YYYY-MM"); }
    }

    public Map<String, Object> resumenTransacciones(String mes) {
        YearMonth periodo = parseMes(mes);
        LocalDateTime inicio = periodo.atDay(1).atStartOfDay();
        LocalDateTime fin = periodo.plusMonths(1).atDay(1).atStartOfDay();
        Double totalCalculado = loteRepositorio.sumarFletesPorPeriodo(inicio, fin);
        Double comisionCalculada = loteRepositorio.sumarComisionesPorPeriodo(inicio, fin);
        double total = totalCalculado == null ? 0.0 : totalCalculado;
        double comision = comisionCalculada == null ? 0.0 : comisionCalculada;
        return Map.of("mes", periodo.toString(), "totalTransado", total, "comisionAcumulada", comision);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> ahorroProductor(Integer idProductor) {
        List<Carga> cargas = cargaRepositorio.listarCargasEntregadasPorProductor(idProductor);
        double ahorroTemporada = 0.0;
        double ahorroAnual = 0.0;
        Set<Integer> lotesContados = new HashSet<>();
        YearMonth mesActual = YearMonth.now();
        Map<YearMonth, Double> ahorroMensual = new LinkedHashMap<>();
        for (int i = 5; i >= 0; i--) ahorroMensual.put(mesActual.minusMonths(i), 0.0);
        for (Carga carga : cargas) {
            if ("cancelada".equals(carga.getEstadoCarga())) continue;
            Lote lote = carga.getLote();
            if (lote == null || lote.getFleteTotal() == null || carga.getTarifaPropuesta() == null) continue;
            Double pesoTotal = cargaRepositorio.sumarPesoPorLote(lote.getIdLote());
            if (pesoTotal == null || pesoTotal <= 0 || carga.getPesoKg() == null) continue;
            // Estimación: tarifa propuesta como referencia de viaje individual menos la parte
            // proporcional del flete consolidado asignada por peso de la carga.
            double costoCompartido = lote.getFleteTotal() * (carga.getPesoKg() / pesoTotal);
            double ahorro = Math.max(0.0, carga.getTarifaPropuesta() - costoCompartido);
            ahorroTemporada += ahorro;
            if (lote.getFechaLlegada() != null) {
                YearMonth mesEntrega = YearMonth.from(lote.getFechaLlegada());
                if (ahorroMensual.containsKey(mesEntrega)) ahorroMensual.merge(mesEntrega, ahorro, Double::sum);
                if (mesEntrega.getYear() == mesActual.getYear() && !mesEntrega.isAfter(mesActual)) ahorroAnual += ahorro;
            }
            lotesContados.add(lote.getIdLote());
        }
        Map<String, Object> respuesta = new LinkedHashMap<>();
        respuesta.put("ahorroTemporada", redondear(ahorroTemporada));
        respuesta.put("ahorroMesActual", redondear(ahorroMensual.get(mesActual)));
        respuesta.put("ahorroAnual", redondear(ahorroAnual));
        respuesta.put("ahorroPorMes", ahorroMensual.entrySet().stream()
                .map(e -> Map.of("mes", e.getKey().toString(), "ahorro", redondear(e.getValue())))
                .toList());
        respuesta.put("totalViajes", (long) lotesContados.size());
        return respuesta;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> reputacionTransportista(Integer idTransportista) {
        usuarioRepositorio.buscarTransportistaPorId(idTransportista).orElseThrow();
        List<Calificacion> calificaciones = calificacionRepositorio.listarPorTransportista(idTransportista);
        double promedio = calificaciones.stream().map(Calificacion::getEstrellas).filter(Objects::nonNull)
                .mapToInt(Short::intValue).average().orElse(0.0);
        List<Map<String, Object>> comentarios = calificaciones.stream().limit(10).map(cal -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("productor", cal.getProductor() == null ? "Usuario" : cal.getProductor().getNombreCompleto());
            item.put("estrellas", cal.getEstrellas());
            item.put("comentario", cal.getComentario());
            return item;
        }).toList();
        Map<String, Object> respuesta = new LinkedHashMap<>();
        respuesta.put("promedioEstrellas", calificaciones.isEmpty() ? null : redondear(promedio));
        respuesta.put("totalResenas", (long) calificaciones.size());
        respuesta.put("totalViajes", loteRepositorio.countByTransportista_IdUsuarioAndEstadoLote(idTransportista, "entregado"));
        respuesta.put("comentarios", comentarios);
        return respuesta;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> resumenProductor(Integer idProductor) {
        YearMonth periodo = YearMonth.now();
        List<Lote> lotes = loteRepositorio.listarLotesEntregadosDeProductorEnPeriodo(
                idProductor, periodo.atDay(1).atStartOfDay(), periodo.plusMonths(1).atDay(1).atStartOfDay());
        double neto = lotes.stream().filter(l -> "pagado".equals(l.getEstadoPago())).mapToDouble(l -> LoteServicios.netoProductor(l,idProductor)).sum();
        return Map.of("totalLotesCompletados", (long) lotes.size(), "montoNetoAcumulado", redondear(neto));
    }

    private double redondear(double valor) { return Math.round(valor * 100.0) / 100.0; }
}
