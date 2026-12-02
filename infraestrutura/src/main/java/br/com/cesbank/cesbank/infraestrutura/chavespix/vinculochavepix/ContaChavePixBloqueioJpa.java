package br.com.cesbank.cesbank.infraestrutura.chavespix.vinculochavepix;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;

@Entity
@Table(name = "CLP_BLOQUEIO_CONTA")
public class ContaChavePixBloqueioJpa {
  @Id
  @NotNull
  @Column(name = "CLP_CONTA", columnDefinition = "text")
  private String conta;

  @SuppressWarnings("NullAway.Init")
  protected ContaChavePixBloqueioJpa() {}

  public ContaChavePixBloqueioJpa(String conta) {
    this.conta = conta;
  }
}