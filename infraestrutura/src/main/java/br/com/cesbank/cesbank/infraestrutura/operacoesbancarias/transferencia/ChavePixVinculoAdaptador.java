package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.transferencia;

import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.ChavePix;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IContaBancariaRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.TipoChavePix;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.spi.*;
import java.util.*;
import org.springframework.stereotype.Component;

@Component
public class ChavePixVinculoAdaptador implements IChavePixConsulta {
  private final IVinculoChavePixLeituraJpa vinculos;
  private final IContaBancariaRepositorio contas;

  public ChavePixVinculoAdaptador(
      IVinculoChavePixLeituraJpa vinculos, IContaBancariaRepositorio contas) {
    this.vinculos = Objects.requireNonNull(vinculos);
    this.contas = Objects.requireNonNull(contas);
  }

  public static br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.TipoChavePix tipoNoCadastro(
      TipoChavePix tipo) {
    return switch (Objects.requireNonNull(tipo)) {
      case CPF -> br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.TipoChavePix.CPF;
      case CNPJ -> br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.TipoChavePix.CNPJ;
      case PHONE -> br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.TipoChavePix.TELEFONE;
      case EMAIL -> br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.TipoChavePix.EMAIL;
      case EVP -> br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.TipoChavePix.ALEATORIA;
    };
  }

  @Override
  public DadosBancarios resolver(TipoChavePix tipo, String chave) {
    Objects.requireNonNull(chave);
    ChavePix chaveCadastrada;
    try {
      chaveCadastrada = new ChavePix(tipoNoCadastro(tipo), chave);
    } catch (IllegalArgumentException erro) {
      throw new ChavePixNaoEncontradaExcecao();
    }
    var contasVinculadas = vinculos.contasComChaveAtiva(chaveCadastrada.identidadeCanonica());
    if (contasVinculadas.isEmpty()) throw new ChavePixNaoEncontradaExcecao();
    try {
      return contas
          .buscarPorIdentificador(new ContaBancariaIdentificador(contasVinculadas.getFirst()))
          .getDadosBancarios();
    } catch (NoSuchElementException erro) {
      throw new ChavePixNaoEncontradaExcecao();
    }
  }
}
