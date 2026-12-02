package br.com.cesbank.cesbank.infraestrutura.investimentos.produtoinvestimento;

import br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento.*;
import br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento.spi.IProdutoInvestimentoRepositorio;
import dev.sauloaraujo.d5.framework.dominio.AgregadoInexistenteExcecao;
import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoRepositorioAbstrato;
import java.util.*;

public final class ProdutoInvestimentoRepositorio
    extends AgregadoRepositorioAbstrato<
        ProdutoInvestimentoIdentificador, ProdutoInvestimento, Long, ProdutoInvestimentoJpa>
    implements IProdutoInvestimentoRepositorio {
  private final IProdutoInvestimentoRepositorioJpa jpa;

  public ProdutoInvestimentoRepositorio(IProdutoInvestimentoRepositorioJpa jpa) {
    super(jpa, ProdutoInvestimentoServico.IDENTIFICADOR_INEXISTENTE_MODELO);
    this.jpa = Objects.requireNonNull(jpa);
  }

  @Override
  protected ProdutoInvestimentoJpa paraJpa(ProdutoInvestimento produto) {
    var j = ProdutoInvestimentoJpa.de(Objects.requireNonNull(produto));
    produto
        .getIdentificador()
        .ifPresent(
            id ->
                jpa.findById(paraIdentificadorJpa(id))
                    .ifPresent(existente -> j.definirVersao(existente.getVersao())));
    return j;
  }

  @Override
  protected ProdutoInvestimento paraAgregado(ProdutoInvestimentoJpa j) {
    return Objects.requireNonNull(j).paraDominio();
  }

  @Override
  protected Long paraIdentificadorJpa(ProdutoInvestimentoIdentificador id) {
    try {
      return Long.valueOf(Objects.requireNonNull(id).toString());
    } catch (NumberFormatException erro) {
      throw new AgregadoInexistenteExcecao(
          ProdutoInvestimentoServico.IDENTIFICADOR_INEXISTENTE_MODELO.formatted(id));
    }
  }

  @Override
  public boolean existePorIdentificador(ProdutoInvestimentoIdentificador id) {
    try {
      return super.existePorIdentificador(id);
    } catch (AgregadoInexistenteExcecao erro) {
      return false;
    }
  }

  @Override
  public boolean existePorNome(String nome, Optional<ProdutoInvestimentoIdentificador> ignorado) {
    Objects.requireNonNull(nome);
    Objects.requireNonNull(ignorado);
    return jpa.existePorNome(nome.trim(), ignorado.map(this::paraIdentificadorJpa).orElse(null));
  }
}
