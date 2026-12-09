package br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta;

import br.com.cesbank.cesbank.dominio.Autorizacao;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IContaBancariaRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.spi.ILancamentoContaRepositorio;
import dev.sauloaraujo.d5.framework.dominio.impl.*;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import java.time.Instant;
import java.util.*;
import org.apache.commons.lang3.*;

public final class LancamentoContaServico
    extends AgregadoServicoAbstrato<
        LancamentoContaIdentificador, LancamentoConta, AgregadoAutorizacoes<LancamentoConta>> {
  public static final String IDENTIFICADOR_INEXISTENTE_MODELO = "Lançamento inexistente: %s";
  private final ILancamentoContaRepositorio lancamentos;
  private final IContaBancariaRepositorio contas;

  public LancamentoContaServico(
      ISegurancaServico seguranca,
      ILancamentoContaRepositorio lancamentos,
      IContaBancariaRepositorio contas) {
    super(seguranca, lancamentos, "Lançamento existente: %s", IDENTIFICADOR_INEXISTENTE_MODELO);
    this.lancamentos = Objects.requireNonNull(lancamentos);
    this.contas = Objects.requireNonNull(contas);
  }

  @Override
  public AgregadoAutorizacoes<LancamentoConta> criarAutorizacoes(
      Optional<LancamentoContaIdentificador> id) {
    Objects.requireNonNull(id);
    boolean administrador =
        getSegurancaServico().possuiAutorizacao(Autorizacao.ADMINISTRADOR.name());
    return new AgregadoAutorizacoes<>(false, administrador, false, false);
  }

  public ResultadoMovimentacao movimentar(
      ContaBancariaIdentificador conta,
      NaturezaLancamento natureza,
      Dinheiro valor,
      String referencia,
      TipoLancamento tipo,
      String descricao,
      Instant instante) {
    Objects.requireNonNull(conta);
    Objects.requireNonNull(natureza);
    Objects.requireNonNull(valor);
    Objects.requireNonNull(tipo);
    Objects.requireNonNull(instante);
    Validate.notBlank(referencia, "Referência da operação obrigatória");
    Validate.notBlank(descricao, "Descrição obrigatória");
    Validate.isTrue(valor.isPositivo(), "O valor da movimentação deve ser maior que zero");
    contas.bloquear(conta);
    if (lancamentos.existePorReferencia(conta, natureza, referencia))
      return ResultadoMovimentacao.efetivado(
          lancamentos.identificarPorReferencia(conta, natureza, referencia));
    var contaBancaria = contas.buscarPorIdentificador(conta);
    if (!contaBancaria.isAtiva())
      return ResultadoMovimentacao.recusado(SituacaoMovimentacao.INDISPONIVEL);
    if (natureza == NaturezaLancamento.DEBITO) {
      if (valor.maiorQue(contaBancaria.getSaldoDisponivel()))
        return ResultadoMovimentacao.recusado(SituacaoMovimentacao.SALDO_INSUFICIENTE);
      contaBancaria.debitar(valor,descricao+" | "+referencia);
    } else contaBancaria.creditar(valor);
    contas.alterar(contaBancaria);
    var lancamento =
        lancamentos.incluir(
            new LancamentoConta(
                Optional.empty(),
                conta,
                natureza,
                tipo,
                valor,
                instante,
                referencia,
                StringUtils.abbreviate(descricao, LancamentoConta.TAMANHO_DESCRICAO)));
    return ResultadoMovimentacao.efetivado(lancamento.getIdentificador().orElseThrow());
  }
}
