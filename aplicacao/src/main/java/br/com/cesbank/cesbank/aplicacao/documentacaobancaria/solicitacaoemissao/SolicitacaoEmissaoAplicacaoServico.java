package br.com.cesbank.cesbank.aplicacao.documentacaobancaria.solicitacaoemissao;

import br.com.cesbank.cesbank.aplicacao.documentacaobancaria.solicitacaoemissao.spi.ISolicitacaoEmissaoAplicacaoRepositorio;
import br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao.*;
import dev.sauloaraujo.d5.framework.aplicacao.IConsultaResultado;
import dev.sauloaraujo.d5.framework.aplicacao.impl.AgregadoAplicacaoServicoAbstrato;
import java.util.Objects;

public final class SolicitacaoEmissaoAplicacaoServico
    extends AgregadoAplicacaoServicoAbstrato<
        SolicitacaoEmissaoIdentificador,
        SolicitacaoEmissao,
        SolicitacaoEmissaoAutorizacoes,
        SolicitacaoEmissaoProjecao,
        SolicitacaoEmissaoConsulta> {
  private final SolicitacaoEmissaoServico dominio;

  public SolicitacaoEmissaoAplicacaoServico(
      ISolicitacaoEmissaoAplicacaoRepositorio repositorio, SolicitacaoEmissaoServico dominio) {
    super(repositorio, dominio);
    this.dominio = Objects.requireNonNull(dominio);
  }

  @Override
  public IConsultaResultado<SolicitacaoEmissaoProjecao> pesquisar(
      SolicitacaoEmissaoConsulta consulta) {
    return super.pesquisar(
        Objects.requireNonNull(consulta).paraCliente(dominio.clienteAutenticado()));
  }
}
