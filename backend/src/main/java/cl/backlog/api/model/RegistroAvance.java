package cl.backlog.api.model;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

@Entity
@Table(name = "registro_avance")
public class RegistroAvance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "obra_id", nullable = false)
    private Obra obra;

    @Column(name = "cantidad_avanzada", nullable = false)
    private Integer cantidadAvanzada;

    @Column(columnDefinition = "TEXT")
    private String nota;

    @Column(name = "registrado_en", nullable = false, updatable = false)
    private OffsetDateTime registradoEn;

    @PrePersist
    protected void alCrear() {
        this.registradoEn = OffsetDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Obra getObra() {
        return obra;
    }

    public void setObra(Obra obra) {
        this.obra = obra;
    }

    public Integer getCantidadAvanzada() {
        return cantidadAvanzada;
    }

    public void setCantidadAvanzada(Integer cantidadAvanzada) {
        this.cantidadAvanzada = cantidadAvanzada;
    }

    public String getNota() {
        return nota;
    }

    public void setNota(String nota) {
        this.nota = nota;
    }

    public OffsetDateTime getRegistradoEn() {
        return registradoEn;
    }
}
