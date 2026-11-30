package br.com.cesbank.cesbank.dominio.credito.contratoemprestimo;

import br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.spi.*;
import dev.sauloaraujo.d5.framework.dominio.impl.*;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import java.util.*;
import org.apache.commons.lang3.Validate;

public final class ContratoEmprestimoServico
    extends AgregadoServicoAbstrato<
        ContratoEmprestimoIdentificador,
        ContratoEmprestimo,
        AgregadoAutorizacoes<ContratoEmprestimo>> {
  public static final String IDENTIFICADOR_INEXISTENTE_MODELO =
      "ContratoEmprestimo inexistente: %s";

  public ContratoEmprestimoServico(
      ISegurancaServico seguranca, IContratoEmprestimoRepositorio repositorio) {
    super(
        seguranca,
        repositorio,
        "ContratoEmprestimo existente: %s",
        IDENTIFICADOR_INEXISTENTE_MODELO);
  }

  @Override
  public AgregadoAutorizacoes<ContratoEmprestimo> criarAutorizacoes(
      Optional<ContratoEmprestimoIdentificador> identificador) {
    Objects.requireNonNull(identificador);
    boolean permitido =
        getSegurancaServico().possuiAutorizacao("USUARIO")
            || getSegurancaServico().possuiAutorizacao("ADMINISTRADOR");
    return new AgregadoAutorizacoes<>(permitido, permitido, false, false);
  }

  @Override
  protected void validarInclusao(ContratoEmprestimo agregado) {
    Validate.isTrue(agregado.getIdentificador().isEmpty(), "Identificador gerado na inclusão");
  }
}
