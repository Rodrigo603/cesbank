package br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo;

import br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.*;
import dev.sauloaraujo.d5.framework.aplicacao.IProjecao;
import java.util.*;

public record ContratoEmprestimoProjecao(
    String identificador,
    String situacao,
    Optional<String> conta,
    String valor,
    String saldoPrincipal,
    List<ParcelaEmprestimo> parcelas,
    List<HistoricoContrato> historico)
    implements IProjecao<ContratoEmprestimo> {
  public ContratoEmprestimoProjecao(
      Long identificador,
      String situacao,
      @org.jspecify.annotations.Nullable String conta,
      java.math.BigDecimal valor,
      java.math.BigDecimal saldoPrincipal) {
    this(
        identificador.toString(),
        situacao,
        Optional.ofNullable(conta),
        valor.toPlainString(),
        saldoPrincipal.toPlainString(),
        List.of(),
        List.of());
  }

  public static ContratoEmprestimoProjecao de(ContratoEmprestimo c) {
    return new ContratoEmprestimoProjecao(
        c.getIdentificador().orElseThrow().toString(),
        c.getSituacao().name(),
        c.getContaVinculada(),
        c.getCondicoes().valor().toPlainString(),
        c.saldoPrincipal().toPlainString(),
        c.getParcelas(),
        c.getHistorico());
  }
}
