package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.transferencia;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.*;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.Objects;

@Embeddable
public class RegistroSituacaoJpa {
  @NotNull
  @Enumerated(EnumType.STRING)
  @Column(name = "TRH_SITUACAO", length = 16)
  private SituacaoTransacao situacao;

  @NotNull
  @Column(name = "TRH_INSTANTE")
  private Instant instante;

  @SuppressWarnings("NullAway.Init")
  protected RegistroSituacaoJpa() {}

  public static RegistroSituacaoJpa de(RegistroSituacao registro) {
    Objects.requireNonNull(registro);
    var j = new RegistroSituacaoJpa();
    j.situacao = registro.situacao();
    j.instante = registro.instante();
    return j;
  }

  public RegistroSituacao paraDominio() {
    return new RegistroSituacao(situacao, instante);
  }
}
