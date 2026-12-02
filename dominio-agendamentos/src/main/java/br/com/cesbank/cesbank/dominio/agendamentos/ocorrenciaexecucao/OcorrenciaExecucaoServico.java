package br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao;

import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.spi.IOcorrenciaExecucaoRepositorio;
import dev.sauloaraujo.d5.framework.dominio.impl.*;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import java.util.*;

public final class OcorrenciaExecucaoServico
    extends AgregadoServicoAbstrato<
        OcorrenciaExecucaoIdentificador,
        OcorrenciaExecucao,
        AgregadoAutorizacoes<OcorrenciaExecucao>> {
  public static final String IDENTIFICADOR_INEXISTENTE_MODELO =
      "OcorrenciaExecucao inexistente: %s";

  public OcorrenciaExecucaoServico(
      ISegurancaServico seguranca, IOcorrenciaExecucaoRepositorio repositorio) {
    super(
        seguranca,
        repositorio,
        "OcorrenciaExecucao existente: %s",
        IDENTIFICADOR_INEXISTENTE_MODELO);
  }

  @Override
  public AgregadoAutorizacoes<OcorrenciaExecucao> criarAutorizacoes(
      Optional<OcorrenciaExecucaoIdentificador> identificador) {
    Objects.requireNonNull(identificador);
    // Ocorrências são acessadas somente pela série, que valida o cliente autenticado.
    return new AgregadoAutorizacoes<>(false, false, false, false);
  }
}
