package br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao.spi;

import br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao.*;
import java.util.*;

/**
 * Consulta somente leitura. Deve restringir todas as respostas ao cliente/conta informados.
 * Comprovante devolve o retrato original, inclusive da conta; não altera a operação financeira.
 */
public interface ITransacoesDocumentoConsulta {
  Set<String> tiposDisponiveis();

  List<LancamentoDocumento> extrato(String cliente, String conta, FiltroExtrato filtro);

  ComprovanteOriginal comprovante(String cliente, String conta, String transacao);
}
