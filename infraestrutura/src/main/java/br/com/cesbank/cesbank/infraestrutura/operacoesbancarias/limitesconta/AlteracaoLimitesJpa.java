package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.limitesconta;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.AlteracaoLimites;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

@Embeddable
public class AlteracaoLimitesJpa {
  @Enumerated(EnumType.STRING)
  @Column(name = "LMA_TIPO", nullable = false, length = 20)
  private br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.TipoLimite tipo;

  @Column(name = "LMA_VALOR_ANTERIOR", nullable = false, precision = 17, scale = 2)
  private BigDecimal valorAnterior;

  @Column(name = "LMA_VALOR_SOLICITADO", nullable = false, precision = 17, scale = 2)
  private BigDecimal valorSolicitado;

  @Column(name = "LMA_SOLICITADA_EM", nullable = false)
  private LocalDateTime solicitadaEm;

  @Column(name = "LMA_VIGENCIA_EM")
  private @Nullable LocalDateTime vigenciaEm;

  @Enumerated(EnumType.STRING)
  @Column(name = "LMA_SITUACAO", nullable = false, length = 20)
  private br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.SituacaoAlteracaoLimites situacao;

  @Column(name = "LMA_CONFIRMADA", nullable = false)
  private boolean confirmada;

  @SuppressWarnings("NullAway.Init")
  protected AlteracaoLimitesJpa() {}

  static AlteracaoLimitesJpa de(AlteracaoLimites a) {
    var j = new AlteracaoLimitesJpa();
    j.tipo = a.limite();
    j.valorAnterior = a.valorAnterior().valor();
    j.valorSolicitado = a.valorSolicitado().valor();
    j.solicitadaEm = a.solicitadaEm();
    j.vigenciaEm = a.vigenciaEm().orElse(null);
    j.situacao = a.situacao();
    j.confirmada = a.confirmada();
    return j;
  }

  AlteracaoLimites paraDominio(String moeda) {
    return new AlteracaoLimites(tipo,
        new br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro(valorAnterior, moeda),
        new br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro(valorSolicitado, moeda),
        solicitadaEm, Optional.ofNullable(vigenciaEm), situacao, confirmada);
  }
}
