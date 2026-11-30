package br.com.cesbank.cesbank.dominio.credito.propostacredito;

import br.com.cesbank.cesbank.dominio.credito.propostacredito.spi.*;
import dev.sauloaraujo.d5.framework.dominio.impl.*;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import java.util.*;
import org.apache.commons.lang3.Validate;

public final class PropostaCreditoServico
    extends AgregadoServicoAbstrato<
        PropostaCreditoIdentificador, PropostaCredito, AgregadoAutorizacoes<PropostaCredito>> {
  public static final String IDENTIFICADOR_INEXISTENTE_MODELO = "PropostaCredito inexistente: %s";

  public PropostaCreditoServico(
      ISegurancaServico seguranca, IPropostaCreditoRepositorio repositorio) {
    super(
        seguranca, repositorio, "PropostaCredito existente: %s", IDENTIFICADOR_INEXISTENTE_MODELO);
  }

  @Override
  public AgregadoAutorizacoes<PropostaCredito> criarAutorizacoes(
      Optional<PropostaCreditoIdentificador> identificador) {
    Objects.requireNonNull(identificador);
    boolean permitido =
        getSegurancaServico().possuiAutorizacao("USUARIO")
            || getSegurancaServico().possuiAutorizacao("ADMINISTRADOR");
    return new AgregadoAutorizacoes<>(permitido, permitido, false, false);
  }

  @Override
  protected void validarInclusao(PropostaCredito agregado) {
    Validate.isTrue(agregado.getIdentificador().isEmpty(), "Identificador gerado na inclusão");
  }
}
