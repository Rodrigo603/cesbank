package br.com.cesbank.cesbank.infraestrutura.documentacaobancaria.arquivogerado;

import br.com.cesbank.cesbank.dominio.documentacaobancaria.arquivogerado.*;
import br.com.cesbank.cesbank.dominio.documentacaobancaria.arquivogerado.spi.IArquivoGeradoRepositorio;
import dev.sauloaraujo.d5.framework.dominio.AgregadoInexistenteExcecao;
import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoRepositorioAbstrato;
import java.util.*;

public final class ArquivoGeradoRepositorio
    extends AgregadoRepositorioAbstrato<
        ArquivoGeradoIdentificador, ArquivoGerado, Long, ArquivoGeradoJpa>
    implements IArquivoGeradoRepositorio {
  private final IArquivoGeradoRepositorioJpa jpa;

  public ArquivoGeradoRepositorio(IArquivoGeradoRepositorioJpa jpa) {
    super(jpa, ArquivoGeradoServico.IDENTIFICADOR_INEXISTENTE_MODELO);
    this.jpa = Objects.requireNonNull(jpa);
  }

  @Override
  protected ArquivoGeradoJpa paraJpa(ArquivoGerado a) {
    var j = ArquivoGeradoJpa.de(Objects.requireNonNull(a));
    a.getIdentificador()
        .ifPresent(
            id ->
                j.definirVersao(jpa.findById(paraIdentificadorJpa(id)).orElseThrow().getVersao()));
    return j;
  }

  @Override
  protected ArquivoGerado paraAgregado(ArquivoGeradoJpa j) {
    return Objects.requireNonNull(j).paraDominio();
  }

  @Override
  protected Long paraIdentificadorJpa(ArquivoGeradoIdentificador id) {
    try {
      return Long.valueOf(Objects.requireNonNull(id).toString());
    } catch (NumberFormatException e) {
      throw new AgregadoInexistenteExcecao("Arquivo inexistente");
    }
  }

  @Override
  public boolean existePorIdentificador(ArquivoGeradoIdentificador id) {
    try {
      return super.existePorIdentificador(id);
    } catch (AgregadoInexistenteExcecao e) {
      return false;
    }
  }
}
