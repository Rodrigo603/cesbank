package br.com.cesbank.cesbank.aplicacao.documentacaobancaria.solicitacaoemissao;

import br.com.cesbank.cesbank.dominio.documentacaobancaria.arquivogerado.FormatoArquivo;
import br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao.*;
import dev.sauloaraujo.d5.framework.aplicacao.IProjecao;
import java.time.Instant;
import java.util.*;
import org.jspecify.annotations.Nullable;

public record SolicitacaoEmissaoProjecao(
    String identificador,
    String protocolo,
    String conta,
    TipoEmissao tipo,
    FormatoArquivo formato,
    Instant solicitadoEm,
    Instant expiraEm,
    SituacaoEmissao situacao,
    Optional<String> falha)
    implements IProjecao<SolicitacaoEmissao> {
  public SolicitacaoEmissaoProjecao {
    Objects.requireNonNull(identificador);
    Objects.requireNonNull(protocolo);
    Objects.requireNonNull(conta);
    Objects.requireNonNull(tipo);
    Objects.requireNonNull(formato);
    Objects.requireNonNull(solicitadoEm);
    Objects.requireNonNull(expiraEm);
    Objects.requireNonNull(situacao);
    Objects.requireNonNull(falha);
  }

  public SolicitacaoEmissaoProjecao(
      Long id,
      String protocolo,
      String conta,
      String tipo,
      String formato,
      Instant solicitado,
      Instant expira,
      String situacao,
      @Nullable String falha) {
    this(
        Objects.requireNonNull(id).toString(),
        protocolo,
        conta,
        TipoEmissao.valueOf(tipo),
        FormatoArquivo.valueOf(formato),
        solicitado,
        expira,
        SituacaoEmissao.valueOf(situacao),
        Optional.ofNullable(falha));
  }

  public boolean isDisponivel() {
    return situacao == SituacaoEmissao.GERADA && Instant.now().isBefore(expiraEm);
  }
}
