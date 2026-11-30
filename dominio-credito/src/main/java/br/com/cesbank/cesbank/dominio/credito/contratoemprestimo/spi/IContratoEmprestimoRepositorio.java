package br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.spi;

import br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.*;
import dev.sauloaraujo.d5.framework.dominio.spi.IAgregadoRepositorio;

public interface IContratoEmprestimoRepositorio
    extends IAgregadoRepositorio<ContratoEmprestimoIdentificador, ContratoEmprestimo> {
  java.util.List<ContratoEmprestimo> ativosDoCliente(String cliente);

  void bloquear(ContratoEmprestimoIdentificador id);

  java.util.List<ContratoEmprestimo> comParcelasVencidas(java.time.LocalDate data);

  boolean existePorProposta(String proposta);

  ContratoEmprestimo buscarPorProposta(String proposta);
}
