package br.com.cesbank.cesbank.infraestrutura.demonstracao;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Objects;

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

/**
 * Dados de demonstração do perfil local: o cartão de crédito ativo do cliente "u", como o da
 * Maria no protótipo. Só é criado se ainda não existir.
 */
@Component
@Profile("local")
@Order(1)
public class DadosDemonstracao implements ApplicationRunner {
	public static final CartaoCreditoIdentificador CARTAO_CLIENTE = new CartaoCreditoIdentificador(
			"5f0c2a1e-7b3d-4c8e-9a6f-2d1b0e4c3a50");

	private static final Logger LOG = LoggerFactory.getLogger(DadosDemonstracao.class);

	private final ICartaoCreditoRepositorio cartaoCreditoRepositorio;

	public DadosDemonstracao(ICartaoCreditoRepositorio cartaoCreditoRepositorio) {
		this.cartaoCreditoRepositorio = Objects.requireNonNull(cartaoCreditoRepositorio);
	}

	@Override
	@Transactional
	public void run(ApplicationArguments argumentos) {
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
}
