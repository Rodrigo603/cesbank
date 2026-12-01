package br.com.cesbank.cesbank.infraestrutura.investimentos.aplicacao;

import br.com.cesbank.cesbank.aplicacao.investimentos.aplicacao.*;
import br.com.cesbank.cesbank.aplicacao.investimentos.aplicacao.spi.IAplicacaoAplicacaoRepositorio;
import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoAplicacaoRepositorioAbstrato;
import java.util.*;
import org.springframework.data.domain.*;

public final class AplicacaoAplicacaoRepositorio
    extends AgregadoAplicacaoRepositorioAbstrato<
        AplicacaoProjecao, IAplicacaoAplicacaoRepositorio.Ordenacao, AplicacaoConsulta>
    implements IAplicacaoAplicacaoRepositorio {
  private final IAplicacaoRepositorioJpa jpa;

  public AplicacaoAplicacaoRepositorio(IAplicacaoRepositorioJpa jpa) {
    this.jpa = Objects.requireNonNull(jpa);
  }

  @Override
  protected Page<AplicacaoProjecao> pesquisar(AplicacaoConsulta consulta, Pageable pageable) {
    return jpa.pesquisar(consulta.cliente(), pageable);
  }

  @Override
  protected String paraPropriedadeOrdenacao(Ordenacao ordenacao) {
    Objects.requireNonNull(ordenacao);
    return "dataAplicacao";
  }

  @Override
  public List<LinhaPosicao> consolidarPorProduto(String cliente) {
    return jpa.consolidarPorProduto(Objects.requireNonNull(cliente));
  }
}
