package br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.spi;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.*;
import dev.sauloaraujo.d5.framework.dominio.spi.IAgregadoRepositorio;
import java.time.Instant;

public interface ITransferenciaRepositorio
    extends IAgregadoRepositorio<IdentificadorPontaAPonta, Transferencia> {
  boolean existePorIdRequisicao(IdRequisicao idRequisicao);

  Transferencia buscarPorIdRequisicao(IdRequisicao idRequisicao);

  Dinheiro somarTransferidoPorContaOrigem(
      ContaBancariaIdentificador conta, Instant inicio, Instant fim);
}
