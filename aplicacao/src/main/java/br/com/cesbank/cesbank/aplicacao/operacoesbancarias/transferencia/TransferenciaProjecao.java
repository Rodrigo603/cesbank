package br.com.cesbank.cesbank.aplicacao.operacoesbancarias.transferencia;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.*;
import dev.sauloaraujo.d5.framework.aplicacao.IProjecao;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import org.jspecify.annotations.Nullable;

public record TransferenciaProjecao(
    String identificador,
    Instant criadaEm,
    String valor,
    String moeda,
    SituacaoTransacao situacao,
    Optional<String> codigoRejeicao,
    FormaDestino forma,
    String destino,
    Optional<String> nomeRecebedor)
    implements IProjecao<Transferencia> {
  public TransferenciaProjecao {
    Objects.requireNonNull(identificador);
    Objects.requireNonNull(criadaEm);
    Objects.requireNonNull(valor);
    Objects.requireNonNull(moeda);
    Objects.requireNonNull(situacao);
    Objects.requireNonNull(codigoRejeicao);
    Objects.requireNonNull(forma);
    Objects.requireNonNull(destino);
    Objects.requireNonNull(nomeRecebedor);
  }

  public TransferenciaProjecao(
      String identificador,
      Instant criadaEm,
      BigDecimal valor,
      String moeda,
      SituacaoTransacao situacao,
      @Nullable RecusaMovimentacao recusa,
      FormaDestino forma,
      @Nullable String chave,
      @Nullable String agencia,
      @Nullable String numero,
      @Nullable String nomeRecebedor) {
    this(
        identificador,
        criadaEm,
        new Dinheiro(valor, moeda).formatado(),
        moeda,
        situacao,
        Optional.ofNullable(recusa).map(RecusaMovimentacao::getCodigo),
        forma,
        forma == FormaDestino.CHAVE_PIX
            ? Objects.toString(chave, "")
            : "Agência " + agencia + " conta " + numero,
        Optional.ofNullable(nomeRecebedor));
  }
}
