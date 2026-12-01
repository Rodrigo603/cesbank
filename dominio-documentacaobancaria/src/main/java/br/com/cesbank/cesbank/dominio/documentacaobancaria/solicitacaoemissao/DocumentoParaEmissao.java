package br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.time.Instant;
import java.util.*;
import org.apache.commons.lang3.Validate;

/**
 * Dados já filtrados e mascarados; nem o renderer nem o navegador recebem dados brutos de
 * terceiros.
 */
public record DocumentoParaEmissao(
    String protocolo,
    TipoEmissao tipo,
    Instant emitidoEm,
    ContaDocumento conta,
    Optional<FiltroExtrato> filtro,
    List<LancamentoDocumento> lancamentos)
    implements IObjetoValor {
  public DocumentoParaEmissao {
    Validate.notBlank(protocolo, "Protocolo obrigatório");
    Objects.requireNonNull(tipo);
    Objects.requireNonNull(emitidoEm);
    Objects.requireNonNull(conta);
    Objects.requireNonNull(filtro);
    lancamentos = List.copyOf(lancamentos);
    Validate.isTrue((tipo == TipoEmissao.EXTRATO) == filtro.isPresent(), "Filtros inconsistentes");
    Validate.isTrue(
        tipo != TipoEmissao.SEGUNDA_VIA || lancamentos.size() == 1,
        "Segunda via exige uma operação");
  }
}
