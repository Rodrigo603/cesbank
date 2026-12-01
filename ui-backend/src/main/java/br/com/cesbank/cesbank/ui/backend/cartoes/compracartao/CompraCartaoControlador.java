package br.com.cesbank.cesbank.ui.backend.cartoes.compracartao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import org.jspecify.annotations.Nullable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.cesbank.cesbank.aplicacao.cartoes.compracartao.CartaoResumo;
import br.com.cesbank.cesbank.aplicacao.cartoes.compracartao.CompraCartaoAplicacaoServico;
import br.com.cesbank.cesbank.aplicacao.cartoes.compracartao.CompraCartaoConsulta;
import br.com.cesbank.cesbank.aplicacao.cartoes.compracartao.CompraCartaoProjecao;
import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.AutorizacaoCompra.Canal;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.CompraCartao;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.CompraCartaoAutorizacoes;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.CompraCartaoIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.CompraCartaoServico;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.OpcaoParcelamento;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.ParcelaCompra;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.CicloFaturamento;
import br.com.cesbank.cesbank.dominio.spi.IRelogio;

import dev.sauloaraujo.d5.framework.ui.AgregadoControladorAbstrato;
import dev.sauloaraujo.d5.framework.ui.Backend;

@RestController
@RequestMapping(Backend.PREFIXO + "cartoes/compra-cartao")
public class CompraCartaoControlador extends
		AgregadoControladorAbstrato<CompraCartaoIdentificador, CompraCartao, CompraCartaoAutorizacoes, CompraCartaoProjecao, CompraCartaoConsulta> {
	private final CompraCartaoServico servico;
	private final CompraCartaoAplicacaoServico servicoAplicacao;
	private final IRelogio relogio;

	public CompraCartaoControlador(CompraCartaoServico servico, CompraCartaoAplicacaoServico servicoAplicacao,
			IRelogio relogio) {
		super(servico, servicoAplicacao);
		this.servico = Objects.requireNonNull(servico);
		this.servicoAplicacao = Objects.requireNonNull(servicoAplicacao);
		this.relogio = Objects.requireNonNull(relogio);
	}

	/** Dados iniciais da rota /cartoes/compra-cartao/compra: cartões do cliente e ciclo atual. */
	@GetMapping("compra")
	public CompraRecurso compra() {
		var hoje = relogio.hoje();
		var ciclo = CicloFaturamento.daData(hoje);
		return new CompraRecurso(servicoAplicacao.resumirCartoes(), hoje, ciclo, ciclo.getDataFechamento(),
				ciclo.getDataVencimento(), ParcelaCompra.QUANTIDADE_MAXIMA,
				CompraCartaoServico.TETO_APROXIMACAO_SEM_SENHA);
	}

	@PostMapping("simular")
	public List<OpcaoParcelamento> simular(@RequestBody SimulacaoRequisicao requisicao) {
		Objects.requireNonNull(requisicao);
		return servico.simular(requisicao.valor(), Objects.requireNonNullElse(requisicao.taxaMensal(), BigDecimal.ZERO));
	}

	@PostMapping("comprar")
	public CompraCartao comprar(@RequestBody CompraRequisicao requisicao) {
		Objects.requireNonNull(requisicao);
		return servico.comprar(requisicao.cartaoCredito(), requisicao.estabelecimento(), requisicao.valor(),
				requisicao.quantidadeParcelas(),
				Objects.requireNonNullElse(requisicao.taxaMensal(), BigDecimal.ZERO), requisicao.canal());
	}

	/** Antecipa uma parcela ainda não faturada, pagando só o principal (RN010). */
	@PostMapping("antecipar")
	public CompraCartaoProjecao antecipar(@RequestBody AntecipacaoRequisicao requisicao) {
		Objects.requireNonNull(requisicao);
		servico.anteciparParcela(requisicao.compra(), requisicao.parcela());
		return new CompraCartaoProjecao(servico.buscar(requisicao.compra()));
	}

	public record AntecipacaoRequisicao(CompraCartaoIdentificador compra, int parcela) {
	}

	public record CompraRecurso(List<CartaoResumo> cartoes, LocalDate hoje, CicloFaturamento cicloAtual,
			LocalDate dataFechamento, LocalDate dataVencimento, int quantidadeMaximaParcelas,
			BigDecimal tetoAproximacaoSemSenha) {
	}

	public record SimulacaoRequisicao(BigDecimal valor, @Nullable BigDecimal taxaMensal) {
	}

	public record CompraRequisicao(CartaoCreditoIdentificador cartaoCredito, String estabelecimento, BigDecimal valor,
			int quantidadeParcelas, @Nullable BigDecimal taxaMensal, Canal canal) {
	}
}
