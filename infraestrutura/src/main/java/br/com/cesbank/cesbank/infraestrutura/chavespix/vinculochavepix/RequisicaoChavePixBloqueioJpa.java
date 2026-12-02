package br.com.cesbank.cesbank.infraestrutura.chavespix.vinculochavepix;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;

@Entity
@Table(name = "RQL_BLOQUEIO_REQUEST")
public class RequisicaoChavePixBloqueioJpa {
  @Id
  @NotNull
  @Column(name = "RQL_REQUEST_ID", length = 36)
  private String requestId;

  @SuppressWarnings("NullAway.Init")
  protected RequisicaoChavePixBloqueioJpa() {}

  public RequisicaoChavePixBloqueioJpa(String requestId) {
    this.requestId = requestId;
  }
}