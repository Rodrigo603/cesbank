package br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta;

import br.com.cesbank.cesbank.dominio.Autorizacao;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.spi.ILancamentoContaRepositorio;
import dev.sauloaraujo.d5.framework.dominio.impl.*;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import java.util.*;

public final class LancamentoContaServico
    extends AgregadoServicoAbstrato<
        LancamentoContaIdentificador, LancamentoConta, AgregadoAutorizacoes<LancamentoConta>> {
  public static final String IDENTIFICADOR_INEXISTENTE_MODELO = "Lançamento inexistente: %s";

  public LancamentoContaServico(
      ISegurancaServico seguranca, ILancamentoContaRepositorio lancamentos) {
    super(seguranca, lancamentos, "Lançamento existente: %s", IDENTIFICADOR_INEXISTENTE_MODELO);
  }

  @Override
  public AgregadoAutorizacoes<LancamentoConta> criarAutorizacoes(
      Optional<LancamentoContaIdentificador> id) {
    Objects.requireNonNull(id);
    boolean administrador =
        getSegurancaServico().possuiAutorizacao(Autorizacao.ADMINISTRADOR.name());
    return new AgregadoAutorizacoes<>(false, administrador, false, false);
  }
}
