package br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento.spi;

import br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento.*;
import dev.sauloaraujo.d5.framework.dominio.spi.IAgregadoRepositorio;
import java.util.Optional;

public interface IProdutoInvestimentoRepositorio
    extends IAgregadoRepositorio<ProdutoInvestimentoIdentificador, ProdutoInvestimento> {
  boolean existePorNome(String nome, Optional<ProdutoInvestimentoIdentificador> ignorado);
}
