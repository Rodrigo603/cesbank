package br.com.cesbank.cesbank.dominio.documentacaobancaria.arquivogerado.spi;

import br.com.cesbank.cesbank.dominio.documentacaobancaria.arquivogerado.*;
import dev.sauloaraujo.d5.framework.dominio.spi.IAgregadoRepositorio;

public interface IArquivoGeradoRepositorio
    extends IAgregadoRepositorio<ArquivoGeradoIdentificador, ArquivoGerado> {}
