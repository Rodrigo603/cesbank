package br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao.spi;

import br.com.cesbank.cesbank.dominio.documentacaobancaria.arquivogerado.*;
import br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao.DocumentoParaEmissao;

public interface IEmissorArquivo {
  ArquivoGerado gerar(DocumentoParaEmissao dados, FormatoArquivo formato);
}
