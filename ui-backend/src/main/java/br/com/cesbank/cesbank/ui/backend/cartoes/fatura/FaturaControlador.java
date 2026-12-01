package br.com.cesbank.cesbank.ui.backend.cartoes.fatura;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.jspecify.annotations.Nullable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.cesbank.cesbank.aplicacao.cartoes.compracartao.CartaoResumo;
import br.com.cesbank.cesbank.aplicacao.cartoes.compracartao.CompraCartaoAplicacaoServico;
import br.com.cesbank.cesbank.aplicacao.cartoes.fatura.FaturaAplicacaoServico;
import br.com.cesbank.cesbank.aplicacao.cartoes.fatura.FaturaConsulta;
import br.com.cesbank.cesbank.aplicacao.cartoes.fatura.FaturaProjecao;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.Fatura;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.FaturaAutorizacoes;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.FaturaIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.FaturaServico;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.FormaPagamento;
import br.com.cesbank.cesbank.dominio.spi.IRelogio;

import dev.sauloaraujo.d5.framework.ui.AgregadoControladorAbstrato;
import dev.sauloaraujo.d5.framework.ui.Backend;

@RestController
@RequestMapping(Backend.PREFIXO + "cartoes/fatura")
public class FaturaControlador extends
		AgregadoControladorAbstrato<FaturaIdentificador, Fatura, FaturaAutorizacoes, FaturaProjecao, FaturaConsulta> {
	private final FaturaServico servico;
	private final FaturaAplicacaoServico servicoAplicacao;
	private final CompraCartaoAplicacaoServico compraCartaoAplicacaoServico;
	private final IRelogio relogio;

	public FaturaControlador(FaturaServico servico, FaturaAplicacaoServico servicoAplicacao,
			CompraCartaoAplicacaoServico compraCartaoAplicacaoServico, IRelogio relogio) {
		super(servico, servicoAplicacao);
		this.servico = Objects.requireNonNull(servico);
		this.servicoAplicacao = Objects.requireNonNull(servicoAplicacao);
		this.compraCartaoAplicacaoServico = Objects.requireNonNull(compraCartaoAplicacaoServico);
		this.relogio = Objects.requireNonNull(relogio);
	}

	/**
	 * Dados iniciais da rota /cartoes/fatura/faturas: os cartões do cliente e a fatura aberta de cada um,
	 * com a prévia dos lançamentos. As faturas fechadas vêm da pesquisa padrão.
	 */
	@GetMapping("faturas")
	public FaturasRecurso faturas() {
		var cartoes = compraCartaoAplicacaoServico.resumirCartoes();
		var abertas = cartoes.stream()
				.flatMap(cartao -> servicoAplicacao.consultarAberta(cartao.getIdentificador()).stream()).toList();
		return new FaturasRecurso(cartoes, relogio.hoje(), abertas);
	}

	/** Registra o pagamento; ele fica em processamento até a liquidação, no dia seguinte (RN005 e RN008). */
	@PostMapping("pagar")
	public FaturaProjecao pagar(@RequestBody PagamentoRequisicao requisicao) {
		Objects.requireNonNull(requisicao);
		return new FaturaProjecao(servico.pagar(requisicao.fatura(), requisicao.forma(),
				Optional.ofNullable(requisicao.valor())));
	}

	public record PagamentoRequisicao(FaturaIdentificador fatura, FormaPagamento forma, @Nullable BigDecimal valor) {
	}

	public record FaturasRecurso(List<CartaoResumo> cartoes, LocalDate hoje, List<FaturaProjecao> abertas) {
	}
}
