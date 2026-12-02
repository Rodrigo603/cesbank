package br.com.cesbank.cesbank.infraestrutura.contestacoes.contestacao;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

import org.springframework.stereotype.Component;

import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.MotivoDevolucao;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.spi.IContaContestada;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.ContaBancaria;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.ContaBancariaIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IContaBancariaRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.LancamentoConta;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.NaturezaLancamento;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.TipoLancamento;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.spi.ILancamentoContaRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.FormaDestino;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.IdentificadorPontaAPonta;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.Transferencia;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.spi.ITransferenciaRepositorio;
import br.com.cesbank.cesbank.dominio.spi.IRelogio;

/**
 * Leva o pedido da contestação (F012) para as contas da F002. A conta não tem operação de bloqueio, então o
 * valor retido é gravado reconstruindo a conta com o campo "bloqueado" ajustado, que a F002 já desconta do
 * saldo disponível. As contas são travadas antes de mudar, como a própria F002 faz na transferência.
 */
@Component
public class ContaContestadaAdaptador implements IContaContestada {
	private final ITransferenciaRepositorio transferencias;
	private final IContaBancariaRepositorio contas;
	private final ILancamentoContaRepositorio lancamentos;
	private final IRelogio relogio;

	public ContaContestadaAdaptador(ITransferenciaRepositorio transferencias, IContaBancariaRepositorio contas,
			ILancamentoContaRepositorio lancamentos, IRelogio relogio) {
		this.transferencias = Objects.requireNonNull(transferencias);
		this.contas = Objects.requireNonNull(contas);
		this.lancamentos = Objects.requireNonNull(lancamentos);
		this.relogio = Objects.requireNonNull(relogio);
	}

	/** Retém o valor na conta que recebeu. Se ela já gastou parte, o disponível fica zerado. */
	@Override
	public void bloquear(String transacao, BigDecimal valor) {
		var destino = travar(buscar(transacao).getContaDestino());
		contas.alterar(comBloqueado(destino, destino.getBloqueado().somar(reais(valor))));
	}

	@Override
	public void liberar(String transacao, BigDecimal valor) {
		var destino = travar(buscar(transacao).getContaDestino());
		contas.alterar(comBloqueado(destino, semNegativo(destino.getBloqueado(), reais(valor))));
	}

	/**
	 * Tudo é validado em memória antes de gravar: se faltar saldo na conta que recebeu, nada muda e a
	 * devolução fica pendente para a próxima rodada da rotina.
	 */
	@Override
	public void devolver(String transacao, BigDecimal valor, MotivoDevolucao motivo, BigDecimal valorBloqueado) {
		var transferencia = buscar(transacao);
		var dinheiro = reais(valor);
		var instante = instante(transferencia);
		transferencia.devolver(
				br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.MotivoDevolucao.valueOf(motivo.name()),
				instante);

		travar(transferencia.getContaOrigem());
		var destinoTravado = travar(transferencia.getContaDestino());
		var destino = comBloqueado(destinoTravado,
				semNegativo(destinoTravado.getBloqueado(), new Dinheiro(valorBloqueado.setScale(2), Dinheiro.REAL)));
		var origem = contas.buscarPorIdentificador(transferencia.getContaOrigem());
		destino.debitar(dinheiro);
		origem.creditar(dinheiro);

		contas.alterar(destino);
		contas.alterar(origem);
		var tipo = transferencia.getDestino().forma() == FormaDestino.CHAVE_PIX ? TipoLancamento.PIX
				: TipoLancamento.TRANSFERENCIA_MESMA_INSTITUICAO;
		var descricao = "Devolução %s da transferência %s".formatted(motivo, transacao);
		lancamentos.incluir(new LancamentoConta(Optional.empty(), transferencia.getContaDestino(),
				NaturezaLancamento.DEBITO, tipo, dinheiro, instante, transacao, descricao));
		lancamentos.incluir(new LancamentoConta(Optional.empty(), transferencia.getContaOrigem(),
				NaturezaLancamento.CREDITO, tipo, dinheiro, instante, transacao, descricao));
		transferencias.alterar(transferencia);
	}

	private Transferencia buscar(String transacao) {
		return transferencias.buscarPorIdentificador(new IdentificadorPontaAPonta(transacao));
	}

	private ContaBancaria travar(ContaBancariaIdentificador conta) {
		contas.bloquear(conta);
		return contas.buscarPorIdentificador(conta);
	}

	/**
	 * A F002 registra as transferências no horário real e a demonstração pode estar com o relógio atrás; a
	 * devolução nunca fica antes do último registro da transferência.
	 */
	private Instant instante(Transferencia transferencia) {
		var agora = relogio.agoraNoFuso().toInstant();
		var ultimo = transferencia.getHistorico().getLast().instante();
		return agora.isBefore(ultimo) ? ultimo : agora;
	}

	private static Dinheiro reais(BigDecimal valor) {
		return new Dinheiro(valor.setScale(2), Dinheiro.REAL);
	}

	private static Dinheiro semNegativo(Dinheiro atual, Dinheiro retirar) {
		return retirar.maiorQue(atual) ? Dinheiro.zero(atual.moeda()) : atual.subtrair(retirar);
	}

	private static ContaBancaria comBloqueado(ContaBancaria conta, Dinheiro bloqueado) {
		return new ContaBancaria(conta.getIdentificador(), conta.getCliente(), conta.getDadosBancarios(),
				conta.getTipoConta(), conta.getTitular(), conta.isAtiva(), conta.getSaldo(), bloqueado,
				conta.getLimites(), conta.getReferenciaAbertura());
	}
}
