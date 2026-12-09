package br.com.cesbank.cesbank.infraestrutura.investimentos.caixinha;

import br.com.cesbank.cesbank.dominio.investimentos.caixinha.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

@Embeddable
public class MovimentoCaixinhaJpa {
  @NotNull
  @Enumerated(EnumType.STRING)
  @Column(name = "CXM_TIPO", length = 7)
  private TipoMovimentoCaixinha tipo;

  @NotNull
  @Column(name = "CXM_VALOR", precision = 17, scale = 2)
  private BigDecimal valor;

  @NotNull
  @Column(name = "CXM_INSTANTE")
  private Instant instante;

  @SuppressWarnings("NullAway.Init")
  protected MovimentoCaixinhaJpa() {}

  static MovimentoCaixinhaJpa de(MovimentoCaixinha m) {
    var j = new MovimentoCaixinhaJpa();
    j.tipo = Objects.requireNonNull(m).tipo();
    j.valor = m.valor().valor();
    j.instante = m.instante();
    return j;
  }

  MovimentoCaixinha paraDominio() {
    return new MovimentoCaixinha(tipo, new Dinheiro(valor, Dinheiro.REAL), instante);
  }
}
