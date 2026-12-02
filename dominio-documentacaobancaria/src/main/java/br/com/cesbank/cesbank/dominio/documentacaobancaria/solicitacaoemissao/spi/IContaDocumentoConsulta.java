package br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao.spi;

import br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao.ContaDocumento;

/** Exige conta do cliente informado; consulta somente leitura. */
public interface IContaDocumentoConsulta {
  ContaDocumento propria(String cliente, String conta);
}
