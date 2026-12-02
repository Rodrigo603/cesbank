package br.com.cesbank.cesbank.infraestrutura.demonstracao;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Objects;
import java.util.NoSuchElementException;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCredito;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCredito.LimitesPorCanal;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.spi.ICartaoCreditoRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.ContaBancaria;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.DadosBancarios;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.LimitesTransferencia;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.TipoConta;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Titular;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IContaBancariaRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.LancamentoConta;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.NaturezaLancamento;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.TipoLancamento;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.spi.ILancamentoContaRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.Comprovante;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.DestinoTransferencia;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.FormaDestino;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.IdRequisicao;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.IdentificadorPontaAPonta;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.ParteComprovante;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.Transferencia;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.spi.ITransferenciaRepositorio;
import br.com.cesbank.cesbank.dominio.spi.IRelogio;

/**
 * Dados de demonstração do perfil local: o cartão de crédito ativo do cliente "u", como o da Maria no
 * protótipo, a conta corrente dela e a conta de uma loja, para transferir e contestar (F002 e F012). Cada um
 * só é criado se ainda não existir. A F002 não tem cadastro de contas próprio, por isso elas nascem aqui.
 * Também nascem aqui duas transferências da Maria para a loja: a tela de transferência da F002 ainda não
 * está nas rotas e o serviço dela depende da associação usuário/cliente, que ninguém implementou ainda.
 * As transferências seguem o mesmo caminho da F002: débito, crédito, lançamentos e comprovante.
 */
@Component
@Profile("local")
@Order(1)
public class DadosDemonstracao implements ApplicationRunner {
	public static final CartaoCreditoIdentificador CARTAO_CLIENTE = new CartaoCreditoIdentificador(
			"5f0c2a1e-7b3d-4c8e-9a6f-2d1b0e4c3a50");

	private static final Logger LOG = LoggerFactory.getLogger(DadosDemonstracao.class);

	public static final DadosBancarios CONTA_CLIENTE = DadosBancarios.cesbank("0001", "7654321");
	public static final DadosBancarios CONTA_LOJA = DadosBancarios.cesbank("0001", "1234567");

	private final ICartaoCreditoRepositorio cartaoCreditoRepositorio;
	private final IContaBancariaRepositorio contaBancariaRepositorio;
	private final ITransferenciaRepositorio transferenciaRepositorio;
	private final ILancamentoContaRepositorio lancamentoContaRepositorio;
	private final IRelogio relogio;

	public DadosDemonstracao(ICartaoCreditoRepositorio cartaoCreditoRepositorio,
			IContaBancariaRepositorio contaBancariaRepositorio, ITransferenciaRepositorio transferenciaRepositorio,
			ILancamentoContaRepositorio lancamentoContaRepositorio, IRelogio relogio) {
		this.cartaoCreditoRepositorio = Objects.requireNonNull(cartaoCreditoRepositorio);
		this.contaBancariaRepositorio = Objects.requireNonNull(contaBancariaRepositorio);
		this.transferenciaRepositorio = Objects.requireNonNull(transferenciaRepositorio);
		this.lancamentoContaRepositorio = Objects.requireNonNull(lancamentoContaRepositorio);
		this.relogio = Objects.requireNonNull(relogio);
	}

	@Override
	@Transactional
	public void run(ApplicationArguments argumentos) {
		criarConta(CONTA_CLIENTE, "u", new Titular("Maria da Silva", "52998224725"), "5000.00");
		criarConta(CONTA_LOJA, "loja", new Titular("Loja Exemplo", "11222333000181"), "300.00");
		transferir("a1b2c3d4-0000-4000-8000-000000000001", "DEMOCESBK01", "150.00", 3);
		transferir("a1b2c3d4-0000-4000-8000-000000000002", "DEMOCESBK02", "89.90", 2);
		if (cartaoCreditoRepositorio.existePorIdentificador(CARTAO_CLIENTE)) {
			return;
		}
		var limite = new BigDecimal("20000.00");
		var cartao = new CartaoCredito(CARTAO_CLIENTE, "u", "0001-0007654321",
				"Demonstração: faixa ALTA, 186 dias de relacionamento", YearMonth.of(2031, 12), limite,
				new LimitesPorCanal(limite, limite, new BigDecimal("2000.00")));
		cartao.ativar();
		cartaoCreditoRepositorio.incluir(cartao);
		LOG.info("Cartão de demonstração criado para o cliente u");
	}

	private void transferir(String requisicao, String sufixo, String valor, int horasAtras) {
		var idRequisicao = new IdRequisicao(requisicao);
		if (transferenciaRepositorio.existePorIdRequisicao(idRequisicao)) {
			return;
		}
		var instante = relogio.agoraNoFuso().minusHours(horasAtras).toInstant();
		var identificador = new IdentificadorPontaAPonta("E" + DadosBancarios.INSTITUICAO_CESBANK
				+ relogio.agoraNoFuso().minusHours(horasAtras).withZoneSameInstant(java.time.ZoneOffset.UTC)
						.format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMddHHmm"))
				+ sufixo);
		var origem = contaBancariaRepositorio.buscarPorDadosBancarios(CONTA_CLIENTE);
		var destino = contaBancariaRepositorio.buscarPorDadosBancarios(CONTA_LOJA);
		var dinheiro = Dinheiro.reais(valor);
		var transferencia = Transferencia.iniciar(identificador, idRequisicao, "u",
				origem.getIdentificador().orElseThrow(), destino.getIdentificador().orElseThrow(),
				DestinoTransferencia.porDadosBancarios(CONTA_LOJA), dinheiro, instante);
		origem.debitar(dinheiro);
		destino.creditar(dinheiro);
		contaBancariaRepositorio.alterar(origem);
		contaBancariaRepositorio.alterar(destino);
		var referencia = identificador.toString();
		lancamentoContaRepositorio.incluir(new LancamentoConta(Optional.empty(), origem.getIdentificador().orElseThrow(),
				NaturezaLancamento.DEBITO, TipoLancamento.TRANSFERENCIA_MESMA_INSTITUICAO, dinheiro, instante, referencia,
				"Transferência enviada para Loja Exemplo"));
		lancamentoContaRepositorio.incluir(new LancamentoConta(Optional.empty(), destino.getIdentificador().orElseThrow(),
				NaturezaLancamento.CREDITO, TipoLancamento.TRANSFERENCIA_MESMA_INSTITUICAO, dinheiro, instante, referencia,
				"Transferência recebida de Maria da Silva"));
		transferencia.efetivar(new Comprovante(identificador, instante, dinheiro, FormaDestino.DADOS_BANCARIOS,
				ParteComprovante.de(origem), ParteComprovante.de(destino)), instante);
		transferenciaRepositorio.incluir(transferencia);
		LOG.info("Transferência de demonstração {} de {} criada para o cliente u", identificador, dinheiro.formatado());
	}

	private void criarConta(DadosBancarios dados, String cliente, Titular titular, String saldo) {
		try {
			contaBancariaRepositorio.buscarPorDadosBancarios(dados);
			return;
		} catch (NoSuchElementException inexistente) {
			// segue para criar
		}
		contaBancariaRepositorio.incluir(new ContaBancaria(Optional.empty(), cliente, dados, TipoConta.CACC, titular,
				true, Dinheiro.reais(saldo), Dinheiro.zero(Dinheiro.REAL), LimitesTransferencia.maximos(), Optional.empty()));
		LOG.info("Conta de demonstração {} criada para o cliente {}", dados.numero(), cliente);
	}
}
