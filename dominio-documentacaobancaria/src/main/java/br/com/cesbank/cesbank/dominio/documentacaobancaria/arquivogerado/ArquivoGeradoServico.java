package br.com.cesbank.cesbank.dominio.documentacaobancaria.arquivogerado;

import br.com.cesbank.cesbank.dominio.documentacaobancaria.arquivogerado.spi.IArquivoGeradoRepositorio;
import dev.sauloaraujo.d5.framework.dominio.impl.*;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import java.util.*;

public final class ArquivoGeradoServico
    extends AgregadoServicoAbstrato<
        ArquivoGeradoIdentificador, ArquivoGerado, AgregadoAutorizacoes<ArquivoGerado>> {
  public static final String IDENTIFICADOR_INEXISTENTE_MODELO = "Arquivo inexistente: %s";

  public ArquivoGeradoServico(ISegurancaServico seguranca, IArquivoGeradoRepositorio repositorio) {
    super(seguranca, repositorio, "Arquivo existente: %s", IDENTIFICADOR_INEXISTENTE_MODELO);
  }

  @Override
  public AgregadoAutorizacoes<ArquivoGerado> criarAutorizacoes(
      Optional<ArquivoGeradoIdentificador> identificador) {
    Objects.requireNonNull(identificador);
    // Conteúdo só é obtido pela solicitação, após titularidade e prazo serem verificados.
    return new AgregadoAutorizacoes<>(false, false, false, false);
  }
}
