package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.lancamentoconta;

import br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo.spi.IOperacoesContaIntegracao;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IContaBancariaRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import org.springframework.stereotype.Component;

@Component
public class OperacoesContaAdaptador implements IOperacoesContaIntegracao {
  private final LancamentoContaServico lancamentos;
  private final IContaBancariaRepositorio contas;

  public OperacoesContaAdaptador(
      LancamentoContaServico lancamentos, IContaBancariaRepositorio contas) {
    this.lancamentos = Objects.requireNonNull(lancamentos);
    this.contas = Objects.requireNonNull(contas);
  }

  @Override
  public Conta consultarConta(String conta) {
    var c = contas.buscarPorIdentificador(new ContaBancariaIdentificador(conta));
    return new Conta(
        conta, Set.of(c.getCliente()), c.isAtiva(), c.getDadosBancarios().isCesbank());
  }

  @Override
  public Resultado creditar(String conta, BigDecimal valor, String referencia) {
    return movimentar(conta, NaturezaLancamento.CREDITO, valor, referencia, "Crédito de empréstimo");
  }

  @Override
  public Resultado debitar(String conta, BigDecimal valor, String referencia) {
    return movimentar(conta, NaturezaLancamento.DEBITO, valor, referencia, "Débito de empréstimo");
  }

  private Resultado movimentar(
      String conta,
      NaturezaLancamento natureza,
      BigDecimal valor,
      String referencia,
      String descricao) {
    var resultado =
        lancamentos.movimentar(
            new ContaBancariaIdentificador(conta),
            natureza,
            new Dinheiro(Objects.requireNonNull(valor), Dinheiro.REAL),
            referencia,
            TipoLancamento.EMPRESTIMO,
            descricao,
            Instant.now());
    return new Resultado(
        resultado.situacao().name(),
        resultado.lancamento().map(Object::toString).orElse(""));
  }
}
