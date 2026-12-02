package br.com.cesbank.cesbank.infraestrutura.agendamentos.ocorrenciaexecucao;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

@Embeddable
public class TentativaDados {
  @NotNull
  @Column(name = "OCT_INSTANTE")
  private Instant instante;

  @NotNull
  @Column(name = "OCT_MOTIVO", columnDefinition = "text")
  private String motivo;

  @SuppressWarnings("NullAway.Init")
  protected TentativaDados() {}

  public TentativaDados(Instant instante, String motivo) {
    this.instante = instante;
    this.motivo = motivo;
  }

  public Instant getInstante() {
    return instante;
  }

  public String getMotivo() {
    return motivo;
  }
}
