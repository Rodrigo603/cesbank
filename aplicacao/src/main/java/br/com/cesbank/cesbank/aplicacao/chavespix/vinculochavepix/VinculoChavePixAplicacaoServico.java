package br.com.cesbank.cesbank.aplicacao.chavespix.vinculochavepix;

import br.com.cesbank.cesbank.aplicacao.chavespix.vinculochavepix.spi.IVinculoChavePixAplicacaoRepositorio;
import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.*;
import dev.sauloaraujo.d5.framework.aplicacao.IConsultaResultado;
import dev.sauloaraujo.d5.framework.aplicacao.impl.AgregadoAplicacaoServicoAbstrato;
import java.util.Objects;

public final class VinculoChavePixAplicacaoServico
    extends AgregadoAplicacaoServicoAbstrato<
        VinculoChavePixIdentificador,
        VinculoChavePix,
        VinculoChavePixAutorizacoes,
        VinculoChavePixProjecao,
        VinculoChavePixConsulta> {
  private final VinculoChavePixServico dominio;

  public VinculoChavePixAplicacaoServico(
      IVinculoChavePixAplicacaoRepositorio repositorio, VinculoChavePixServico dominio) {
    super(repositorio, dominio);
    this.dominio = Objects.requireNonNull(dominio);
  }

  @Override
  public IConsultaResultado<VinculoChavePixProjecao> pesquisar(VinculoChavePixConsulta consulta) {
    return super.pesquisar(
        Objects.requireNonNull(consulta).paraCliente(dominio.clienteAutenticado()));
  }
}