package br.com.cesbank.cesbank.infraestrutura.cadastro.cliente;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;

@Entity
@Table(name = "ACS_ACESSO_CADASTRO")
public class AcessoCadastroJpa {
  @Id
  @Column(name = "ACS_LOGIN")
  private String login;

  @NotNull
  @OneToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "CLI_ID", unique = true)
  private ClienteJpa cliente;

  @SuppressWarnings("NullAway.Init")
  protected AcessoCadastroJpa() {}

  AcessoCadastroJpa(String login, ClienteJpa cliente) {
    this.login = login;
    this.cliente = cliente;
  }

  String cliente() {
    return java.util.Objects.requireNonNull(cliente.getIdentificador()).toString();
  }
}
