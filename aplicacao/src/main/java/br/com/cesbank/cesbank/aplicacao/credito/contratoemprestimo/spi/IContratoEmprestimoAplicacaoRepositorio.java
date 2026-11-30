package br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo.spi;

import br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo.ContratoEmprestimoProjecao;
import dev.sauloaraujo.d5.framework.aplicacao.*;
import dev.sauloaraujo.d5.framework.aplicacao.spi.IAgregadoAplicacaoRepositorio;
import java.util.*;
import org.apache.commons.lang3.Validate;

public interface IContratoEmprestimoAplicacaoRepositorio
    extends IAgregadoAplicacaoRepositorio<
        ContratoEmprestimoProjecao, IContratoEmprestimoAplicacaoRepositorio.Consulta> {
  enum Ordenacao implements IOrdenacao<ContratoEmprestimoProjecao> {
    IDENTIFICADOR
  }

  record Consulta(String cliente, int indicePagina, int tamanhoPagina)
      implements IConsulta<Ordenacao> {
    public Consulta {
      cliente = Validate.notBlank(cliente, "Cliente obrigatório");
      Validate.isTrue(
          indicePagina >= 0 && tamanhoPagina > 0 && tamanhoPagina <= 100, "Paginação inválida");
    }

    public Optional<Ordenacao> getOrdenacao() {
      return Optional.of(Ordenacao.IDENTIFICADOR);
    }

    public boolean isDescendente() {
      return true;
    }

    public int getIndicePagina() {
      return indicePagina;
    }

    public int getTamanhoPagina() {
      return tamanhoPagina;
    }
  }
}
