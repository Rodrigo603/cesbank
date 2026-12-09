package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.contabancaria;

import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.*;
import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.spi.IContaChavesPixConsulta;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IContaBancariaRepositorio;
import java.util.Objects;
import org.springframework.stereotype.Component;

@Component
public class ContaChavesPixAdaptador implements IContaChavesPixConsulta {
  private final IContaBancariaRepositorio contas;

  public ContaChavesPixAdaptador(IContaBancariaRepositorio contas) {
    this.contas = Objects.requireNonNull(contas);
  }

  @Override
  public TitularContaChavePix consultar(String cliente, String conta) {
    Objects.requireNonNull(cliente);
    var c = contas.buscarPorIdentificador(new ContaBancariaIdentificador(conta));
    var titular=c.getTitulares().stream().filter(t->t.cliente().equals(cliente)).findFirst()
      .orElseThrow(()->new java.util.NoSuchElementException("Conta inexistente")).titular();
    var documento = titular.documento();
    boolean abertaPeloCadastro = c.getReferenciaAbertura().isPresent();
    return new TitularContaChavePix(
        cliente,
        conta,
        documento.length() == 11 ? TipoPessoa.PF : TipoPessoa.PJ,
        documento,
        titular.nome(),
        c.isAtiva(),
        abertaPeloCadastro,
        abertaPeloCadastro);
  }
}
