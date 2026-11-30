package br.com.cesbank.cesbank.infraestrutura.credito.contratoemprestimo;

import br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo.*;
import br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo.spi.IContratoEmprestimoAplicacaoRepositorio;
import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoAplicacaoRepositorioAbstrato;
import java.util.*;
import org.springframework.data.domain.*;

public final class ContratoEmprestimoAplicacaoRepositorio
    extends AgregadoAplicacaoRepositorioAbstrato<
        ContratoEmprestimoProjecao,
        IContratoEmprestimoAplicacaoRepositorio.Ordenacao,
        IContratoEmprestimoAplicacaoRepositorio.Consulta>
    implements IContratoEmprestimoAplicacaoRepositorio {
  private final IContratoEmprestimoRepositorioJpa jpa;

  public ContratoEmprestimoAplicacaoRepositorio(IContratoEmprestimoRepositorioJpa jpa) {
    this.jpa = Objects.requireNonNull(jpa);
  }

  @Override
  protected Page<ContratoEmprestimoProjecao> pesquisar(Consulta consulta, Pageable pageable) {
    return jpa.pesquisar(consulta.cliente(), pageable);
  }

  @Override
  protected String paraPropriedadeOrdenacao(Ordenacao ordenacao) {
    Objects.requireNonNull(ordenacao);
    return "identificador";
  }
}
