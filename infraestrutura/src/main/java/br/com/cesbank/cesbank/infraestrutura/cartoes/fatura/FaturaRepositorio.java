package br.com.cesbank.cesbank.infraestrutura.cartoes.fatura;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.CompraCartaoIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.CicloFaturamento;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.Fatura;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.FaturaIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.FaturaServico;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.LancamentoFatura;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.MudancaSituacaoFatura;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.PagamentoFatura;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.spi.IFaturaRepositorio;
import br.com.cesbank.cesbank.infraestrutura.cartoes.cartaocredito.ICartaoCreditoRepositorioJpa;

import dev.sauloaraujo.d5.framework.dominio.AgregadoInexistenteExcecao;
import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoRepositorioAbstrato;

public class FaturaRepositorio extends AgregadoRepositorioAbstrato<FaturaIdentificador, Fatura, Long, FaturaJpa>
		implements IFaturaRepositorio {
	private final IFaturaRepositorioJpa repositorioJpa;
	private final ICartaoCreditoRepositorioJpa cartaoCreditoRepositorioJpa;

	public FaturaRepositorio(IFaturaRepositorioJpa repositorioJpa,
			ICartaoCreditoRepositorioJpa cartaoCreditoRepositorioJpa) {
		super(repositorioJpa, FaturaServico.IDENTIFICADOR_INEXISTENTE_MODELO);
		this.repositorioJpa = Objects.requireNonNull(repositorioJpa);
		this.cartaoCreditoRepositorioJpa = Objects.requireNonNull(cartaoCreditoRepositorioJpa);
	}

	@Override
	protected FaturaJpa paraJpa(Fatura agregado) {
		Objects.requireNonNull(agregado);
		var identificador = agregado.getIdentificador().map(this::paraIdentificadorJpa).orElse(null);
		var cartao = cartaoCreditoRepositorioJpa.getReferenceById(agregado.getCartaoCredito().toString());
		var lancamentos = agregado.getLancamentos().stream()
				.map(l -> new LancamentoFaturaJpa(l.getTipo(), l.getData(), l.getDescricao(), l.getValor(),
						l.getCompra().map(compra -> Long.valueOf(compra.toString())).orElse(null), l.isSuspenso(),
						l.isRetomado()))
				.toList();
		var historico = agregado.getHistorico().stream()
				.map(m -> new MudancaSituacaoFaturaJpa(m.getSituacao(), m.getMomento(), m.getResponsavel())).toList();
		var pagamentos = agregado.getPagamentos().stream().map(p -> new PagamentoFaturaJpa(p.getForma(), p.getValor(),
				p.getMomentoRegistro(), p.getResponsavel(), p.getMomentoLiquidacao().orElse(null))).toList();
		return new FaturaJpa(identificador, cartao, agregado.getCiclo().toString(), agregado.getSituacao(),
				agregado.getValorTotal(), agregado.getValorMinimo(), agregado.getSaldoDevedor(),
				agregado.getSaldoTransferido().orElse(null), agregado.isBloqueouCartao(), lancamentos, historico,
				pagamentos);
	}

	@Override
	protected Fatura paraAgregado(FaturaJpa entidadeJpa) {
		Objects.requireNonNull(entidadeJpa);
		var identificador = new FaturaIdentificador(Objects.requireNonNull(entidadeJpa.getIdentificador()).toString());
		var lancamentos = entidadeJpa.getLancamentos().stream()
				.map(l -> new LancamentoFatura(l.getTipo(), l.getData(), l.getDescricao(), l.getValor(),
						Optional.ofNullable(l.getCompra()).map(compra -> new CompraCartaoIdentificador(compra.toString())),
						l.isSuspenso(), l.isRetomado()))
				.toList();
		var historico = entidadeJpa.getHistorico().stream()
				.map(m -> new MudancaSituacaoFatura(m.getSituacao(), m.getMomento(), m.getResponsavel())).toList();
		var pagamentos = entidadeJpa.getPagamentos().stream().map(p -> new PagamentoFatura(p.getForma(), p.getValor(),
				p.getMomentoRegistro(), p.getResponsavel(), Optional.ofNullable(p.getMomentoLiquidacao()))).toList();
		return new Fatura(Optional.of(identificador),
				new CartaoCreditoIdentificador(entidadeJpa.getCartaoCredito().getIdentificador()),
				new CicloFaturamento(entidadeJpa.getCiclo()), lancamentos, historico, pagamentos,
				Optional.ofNullable(entidadeJpa.getSaldoTransferido()), entidadeJpa.isBloqueouCartao());
	}

	@Override
	protected Long paraIdentificadorJpa(FaturaIdentificador identificador) {
		Objects.requireNonNull(identificador);
		return converter(identificador).orElseThrow(() -> new AgregadoInexistenteExcecao(
				FaturaServico.IDENTIFICADOR_INEXISTENTE_MODELO.formatted(identificador)));
	}

	private static Optional<Long> converter(FaturaIdentificador identificador) {
		try {
			return Optional.of(Long.valueOf(identificador.toString()));
		} catch (NumberFormatException excecao) {
			return Optional.empty();
		}
	}

	@Override
	public boolean existePorIdentificador(FaturaIdentificador identificador) {
		Objects.requireNonNull(identificador);
		return converter(identificador).isPresent() && super.existePorIdentificador(identificador);
	}

	@Override
	public Optional<Fatura> buscarAberta(CartaoCreditoIdentificador cartaoCredito) {
		Objects.requireNonNull(cartaoCredito);
		return repositorioJpa.buscarAberta(cartaoCredito.toString()).map(this::paraAgregado);
	}

	@Override
	public Optional<Fatura> buscarPorCiclo(CartaoCreditoIdentificador cartaoCredito, CicloFaturamento ciclo) {
		Objects.requireNonNull(cartaoCredito);
		Objects.requireNonNull(ciclo);
		return repositorioJpa.buscarPorCiclo(cartaoCredito.toString(), ciclo.toString()).map(this::paraAgregado);
	}

	@Override
	public List<Fatura> pesquisarEmCobranca(CartaoCreditoIdentificador cartaoCredito) {
		Objects.requireNonNull(cartaoCredito);
		return repositorioJpa.pesquisarEmCobranca(cartaoCredito.toString()).stream().map(this::paraAgregado).toList();
	}

	@Override
	public List<Fatura> pesquisarDisponiveis(CartaoCreditoIdentificador cartaoCredito) {
		Objects.requireNonNull(cartaoCredito);
		return repositorioJpa.pesquisarFechadas(cartaoCredito.toString()).stream().map(this::paraAgregado).toList();
	}

	@Override
	public Optional<Fatura> buscarQueBloqueouCartao(CartaoCreditoIdentificador cartaoCredito) {
		Objects.requireNonNull(cartaoCredito);
		return repositorioJpa.buscarQueBloqueouCartao(cartaoCredito.toString()).map(this::paraAgregado);
	}

	@Override
	public BigDecimal somarSaldoDevedor(CartaoCreditoIdentificador cartaoCredito) {
		Objects.requireNonNull(cartaoCredito);
		return repositorioJpa.somarSaldoDevedor(cartaoCredito.toString());
	}
}
