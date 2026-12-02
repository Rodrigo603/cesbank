package br.com.cesbank.cesbank.infraestrutura.documentacaobancaria.solicitacaoemissao;

import br.com.cesbank.cesbank.aplicacao.documentacaobancaria.solicitacaoemissao.*;
import br.com.cesbank.cesbank.aplicacao.documentacaobancaria.solicitacaoemissao.spi.ISolicitacaoEmissaoAplicacaoRepositorio;
import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoAplicacaoRepositorioAbstrato;
import java.util.Objects;
import org.springframework.data.domain.*;

public final class SolicitacaoEmissaoAplicacaoRepositorio
    extends AgregadoAplicacaoRepositorioAbstrato<
        SolicitacaoEmissaoProjecao,
        ISolicitacaoEmissaoAplicacaoRepositorio.Ordenacao,
        SolicitacaoEmissaoConsulta>
    implements ISolicitacaoEmissaoAplicacaoRepositorio {
  private final ISolicitacaoEmissaoRepositorioJpa jpa;

  public SolicitacaoEmissaoAplicacaoRepositorio(ISolicitacaoEmissaoRepositorioJpa jpa) {
    this.jpa = Objects.requireNonNull(jpa);
  }

  @Override
  protected Page<SolicitacaoEmissaoProjecao> pesquisar(
      SolicitacaoEmissaoConsulta consulta, Pageable pageable) {
    return jpa.pesquisar(consulta.cliente(), pageable);
  }

  @Override
  protected String paraPropriedadeOrdenacao(Ordenacao ordenacao) {
    Objects.requireNonNull(ordenacao);
    return "identificador";
  }
}
