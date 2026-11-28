package com.upc.agrodirecto.entidades;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "lote")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class Lote {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer idLote;

	private String codigoLote;

    @com.fasterxml.jackson.annotation.JsonIgnore
    @Column(name = "codigo_entrega", nullable = false, unique = true, length = 16)
    private String codigoEntrega = java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase(java.util.Locale.ROOT);

	@ManyToOne
	@JoinColumn(name = "id_transportista")
	private Usuario transportista;

	private String estadoLote; // formandose | confirmado | en_transito | con_retraso | entregado | cancelado
	private LocalDateTime fechaCreacion;

	// Datos del viaje (antes tabla viaje)
	private String origen;
	private String destino;
	private Double latitudOrigen;
	private Double longitudOrigen;
	private Double latitudDestino;
	private Double longitudDestino;
	private LocalDateTime fechaSalida;
	private LocalDateTime fechaLlegada;
	private Double latitud;
	private Double longitud;
	private LocalDateTime fechaActualizacion;
	private String motivoRetraso;
	private LocalDateTime eta;
	private Double fleteTotal;

	// Datos de la transaccion (antes tabla transaccion)
	private Double porcentajeComision;
	private Double montoComision;
	private Double montoNeto;
	private String estadoPago; // pendiente | pagado
	private LocalDateTime fechaTransaccion;

	// Necesario para EP21 (detalle de lote consolidado): LEFT JOIN FETCH l.cargas
	@OneToMany(mappedBy = "lote")
	private List<Carga> cargas;
}
