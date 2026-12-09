package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.lancamentoconta;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IContaBancariaRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.spi.ILancamentoContaRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.PagamentoBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.spi.IOperacoesContaBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.TransferenciaServico;
import java.time.Instant;
import java.util.*;
import org.springframework.stereotype.Component;

@Component
public class OperacoesContaBoletoAdaptador implements IOperacoesContaBoleto {
  public static final String CONTA_NAO_ENCONTRADA = "Conta pagadora não encontrada.";
  public static final String DESCRICAO = "Pagamento de boleto";
  private final IContaBancariaRepositorio contas;
  private final ILancamentoContaRepositorio lancamentos;
  private final LancamentoContaServico movimentacoes;
  private final TransferenciaServico limites;

  public OperacoesContaBoletoAdaptador(
      IContaBancariaRepositorio contas,
      ILancamentoContaRepositorio lancamentos,
      LancamentoContaServico movimentacoes,
      TransferenciaServico limites) {
    this.contas = Objects.requireNonNull(contas);
    this.lancamentos = Objects.requireNonNull(lancamentos);
    this.movimentacoes = Objects.requireNonNull(movimentacoes);
    this.limites = Objects.requireNonNull(limites);
  }

  @Override
  public void validarTitularidade(String cliente, String conta) {
    Objects.requireNonNull(cliente);
    var pagadora = buscar(Objects.requireNonNull(conta));
    if (!pagadora.getCliente().equals(cliente)) throw new NoSuchElementException(CONTA_NAO_ENCONTRADA);
    if (!pagadora.isAtiva())
      throw new IllegalStateException(RecusaMovimentacao.CONTA_INEXISTENTE_OU_INATIVA.mensagem());
  }

  @Override
  public void debitar(PagamentoBoleto pagamento) {
    Objects.requireNonNull(pagamento);
    var id = buscar(pagamento.getContaPagadora()).getIdentificador().orElseThrow();
    var referencia =
        LancamentoConta.PREFIXO_REFERENCIA_BOLETO + pagamento.getIdentificador().orElseThrow();
    var valor = new Dinheiro(pagamento.getValorPago(), Dinheiro.REAL);
    contas.bloquear(id);
    if (lancamentos.existePorReferencia(id, NaturezaLancamento.DEBITO, referencia)) return;
    var conta = contas.buscarPorIdentificador(id);
    if (!conta.isAtiva())
      throw new IllegalStateException(RecusaMovimentacao.CONTA_INEXISTENTE_OU_INATIVA.mensagem());
    var instante = Instant.now();
    var recusa = limites.avaliarDebitoDiario(conta, valor, instante);
    if (recusa.isPresent()) throw new IllegalStateException(recusa.orElseThrow().mensagem());
    var resultado =
        movimentacoes.movimentar(
            id,
            NaturezaLancamento.DEBITO,
            valor,
            referencia,
            TipoLancamento.BOLETO,
            DESCRICAO,
            instante);
    switch (resultado.situacao()) {
      case EFETIVADO -> {}
      case SALDO_INSUFICIENTE ->
          throw new IllegalStateException(RecusaMovimentacao.SALDO_INSUFICIENTE.mensagem());
      case INDISPONIVEL ->
          throw new IllegalStateException(
              RecusaMovimentacao.CONTA_INEXISTENTE_OU_INATIVA.mensagem());
    }
  }

  @Override
  public Optional<PagamentoBoleto.ContaOriginal> contaOriginal(String conta) {
    var original = buscar(conta);
    var dados = original.getDadosBancarios();
    return Optional.of(new PagamentoBoleto.ContaOriginal(
        dados.agencia(), dados.numero(), original.getTitular().nome()));
  }

  private ContaBancaria buscar(String conta) {
    try {
      return contas.buscarPorIdentificador(new ContaBancariaIdentificador(conta));
    } catch (NoSuchElementException erro) {
      throw new NoSuchElementException(CONTA_NAO_ENCONTRADA);
    }
  }
}
