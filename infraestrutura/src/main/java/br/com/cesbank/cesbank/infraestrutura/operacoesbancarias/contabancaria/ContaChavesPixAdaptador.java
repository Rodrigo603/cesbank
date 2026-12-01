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
    var documento = c.getTitular().documento();
    boolean abertaPeloCadastro = c.getReferenciaAbertura().isPresent();
    return new TitularContaChavePix(
        c.getCliente(),
        conta,
        documento.length() == 11 ? TipoPessoa.PF : TipoPessoa.PJ,
        documento,
        c.getTitular().nome(),
        c.isAtiva(),
        abertaPeloCadastro,
        abertaPeloCadastro);
  }
}
