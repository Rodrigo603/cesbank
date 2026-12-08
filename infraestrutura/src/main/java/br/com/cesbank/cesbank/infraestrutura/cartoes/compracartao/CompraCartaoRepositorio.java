package br.com.cesbank.cesbank.infraestrutura.cartoes.compracartao;

import java.util.stream.Collectors;

import java.util.Set;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.AutorizacaoCompraIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.CompraCartao;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.CompraCartaoIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.CompraCartaoServico;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.ParcelaCompra;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.spi.ICompraCartaoRepositorio;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.CicloFaturamento;
import br.com.cesbank.cesbank.infraestrutura.cartoes.cartaocredito.ICartaoCreditoRepositorioJpa;

import dev.sauloaraujo.d5.framework.dominio.AgregadoInexistenteExcecao;
import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoRepositorioAbstrato;

public class CompraCartaoRepositorio
		extends AgregadoRepositorioAbstrato<CompraCartaoIdentificador, CompraCartao, Long, CompraCartaoJpa>
		implements ICompraCartaoRepositorio {
	private final ICompraCartaoRepositorioJpa repositorioJpa;
	private final ICartaoCreditoRepositorioJpa cartaoCreditoRepositorioJpa;

	public CompraCartaoRepositorio(ICompraCartaoRepositorioJpa repositorioJpa,
			ICartaoCreditoRepositorioJpa cartaoCreditoRepositorioJpa) {
		super(repositorioJpa, CompraCartaoServico.IDENTIFICADOR_INEXISTENTE_MODELO);
		this.repositorioJpa = Objects.requireNonNull(repositorioJpa);
		this.cartaoCreditoRepositorioJpa = Objects.requireNonNull(cartaoCreditoRepositorioJpa);
	}

	@Override
	protected CompraCartaoJpa paraJpa(CompraCartao agregado) {
		Objects.requireNonNull(agregado);
		var identificador = agregado.getIdentificador().map(this::paraIdentificadorJpa).orElse(null);
		var cartao = cartaoCreditoRepositorioJpa.getReferenceById(agregado.getCartaoCredito().toString());
		var parcelas = agregado.getParcelas().stream().map(p -> new ParcelaCompraJpa(p.getNumero(),
				p.getQuantidade(), p.getPrincipal(), p.getEncargos(), p.getCiclo().toString(),
				p.getAntecipadaEm().orElse(null))).toList();
		return new CompraCartaoJpa(identificador, cartao, agregado.getAutorizacaoCompra().toString(),
				agregado.getEstabelecimento(), agregado.getValor(), agregado.getTaxaMensal(), agregado.getCanal(),
				agregado.getDataCompra(), parcelas, agregado.getContestacao().orElse(null));
	}

	@Override
	protected CompraCartao paraAgregado(CompraCartaoJpa entidadeJpa) {
		Objects.requireNonNull(entidadeJpa);
		var identificador = new CompraCartaoIdentificador(
				Objects.requireNonNull(entidadeJpa.getIdentificador()).toString());
		var parcelas = entidadeJpa.getParcelas().stream().map(p -> new ParcelaCompra(p.getNumero(),
				p.getQuantidade(), p.getPrincipal(), p.getEncargos(), new CicloFaturamento(p.getCiclo()),
				Optional.ofNullable(p.getAntecipadaEm()))).toList();
		return new CompraCartao(Optional.of(identificador),
				new CartaoCreditoIdentificador(entidadeJpa.getCartaoCredito().getIdentificador()),
				new AutorizacaoCompraIdentificador(entidadeJpa.getAutorizacaoCompra()),
				entidadeJpa.getEstabelecimento(), entidadeJpa.getValor(), entidadeJpa.getTaxaMensal(),
				entidadeJpa.getCanal(), entidadeJpa.getDataCompra(), parcelas,
				Optional.ofNullable(entidadeJpa.getContestacao()));
	}

	@Override
	protected Long paraIdentificadorJpa(CompraCartaoIdentificador identificador) {
		Objects.requireNonNull(identificador);
		return converter(identificador).orElseThrow(() -> new AgregadoInexistenteExcecao(
				CompraCartaoServico.IDENTIFICADOR_INEXISTENTE_MODELO.formatted(identificador)));
	}

	private static Optional<Long> converter(CompraCartaoIdentificador identificador) {
		try {
			return Optional.of(Long.valueOf(identificador.toString()));
		} catch (NumberFormatException excecao) {
			return Optional.empty();
		}
	}

	@Override
	public boolean existePorIdentificador(CompraCartaoIdentificador identificador) {
		Objects.requireNonNull(identificador);
		return converter(identificador).isPresent() && super.existePorIdentificador(identificador);
	}

	/** O ciclo AAAA-MM ordena como texto na mesma ordem que no calendário. */
	@Override
	public BigDecimal somarPrincipalAPartirDoCiclo(CartaoCreditoIdentificador cartaoCredito, CicloFaturamento ciclo) {
		Objects.requireNonNull(cartaoCredito);
		Objects.requireNonNull(ciclo);
		return repositorioJpa.somarPrincipalAPartirDoCiclo(cartaoCredito.toString(), ciclo.toString());
	}

	@Override
	public List<CompraCartao> pesquisarPorCiclo(CartaoCreditoIdentificador cartaoCredito, CicloFaturamento ciclo) {
		Objects.requireNonNull(cartaoCredito);
		Objects.requireNonNull(ciclo);
		return repositorioJpa.pesquisarPorCiclo(cartaoCredito.toString(), ciclo.toString()).stream()
				.map(this::paraAgregado).toList();
	}

	@Override
	public Set<AutorizacaoCompraIdentificador> listarAutorizacoesDoCartao(CartaoCreditoIdentificador cartaoCredito) {
		Objects.requireNonNull(cartaoCredito);
		return repositorioJpa.listarAutorizacoesDoCartao(cartaoCredito.toString()).stream()
				.map(AutorizacaoCompraIdentificador::new).collect(Collectors.toUnmodifiableSet());
	}
}
