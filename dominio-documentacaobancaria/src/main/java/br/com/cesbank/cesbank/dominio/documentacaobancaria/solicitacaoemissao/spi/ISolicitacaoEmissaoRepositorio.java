package br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao.spi;

import br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao.*;
import dev.sauloaraujo.d5.framework.dominio.spi.IAgregadoRepositorio;
import java.time.Instant;
import java.util.List;

public interface ISolicitacaoEmissaoRepositorio
    extends IAgregadoRepositorio<SolicitacaoEmissaoIdentificador, SolicitacaoEmissao> {
  void bloquear(SolicitacaoEmissaoIdentificador identificador);

  List<SolicitacaoEmissaoIdentificador> vencidas(Instant instante, int limite);
}
