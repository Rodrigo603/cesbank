package br.com.cesbank.cesbank.infraestrutura.contestacoes.contestacao;

import java.time.format.DateTimeFormatter;
import java.util.Objects;
import java.util.Optional;

import org.springframework.stereotype.Component;

import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.spi.ICartaoCreditoRepositorio;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.CompraCartao;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.CompraCartaoIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.spi.ICompraCartaoRepositorio;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.ObjetoContestado;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.TipoObjetoContestado;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.spi.IObjetosContestaveis;

/**
 * Traduz uma compra do cartão (F011) no objeto que a contestação entende. A transação da conta depende da
 * F002, que ainda não existe; até lá, não há transação de conta a contestar.
 */
@Component
public class ObjetosContestaveisAdaptador implements IObjetosContestaveis {
	private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

	private final ICompraCartaoRepositorio compraCartaoRepositorio;
	private final ICartaoCreditoRepositorio cartaoCreditoRepositorio;

	public ObjetosContestaveisAdaptador(ICompraCartaoRepositorio compraCartaoRepositorio,
			ICartaoCreditoRepositorio cartaoCreditoRepositorio) {
		this.compraCartaoRepositorio = Objects.requireNonNull(compraCartaoRepositorio);
		this.cartaoCreditoRepositorio = Objects.requireNonNull(cartaoCreditoRepositorio);
	}

	@Override
	public Optional<ObjetoContestado> buscar(TipoObjetoContestado tipo, String referencia) {
		Objects.requireNonNull(tipo);
		Objects.requireNonNull(referencia);
		return switch (tipo) {
		case COMPRA_CARTAO -> buscarCompra(referencia);
		case TRANSACAO_CONTA -> Optional.empty();
		};
	}

	private Optional<ObjetoContestado> buscarCompra(String referencia) {
		var identificador = new CompraCartaoIdentificador(referencia);
		if (!compraCartaoRepositorio.existePorIdentificador(identificador)) {
			return Optional.empty();
		}
		return Optional.of(paraObjeto(compraCartaoRepositorio.buscarPorIdentificador(identificador)));
	}

	ObjetoContestado paraObjeto(CompraCartao compra) {
		var titular = cartaoCreditoRepositorio.buscarPorIdentificador(compra.getCartaoCredito()).getTitular();
		var descricao = "%s em %s".formatted(compra.getEstabelecimento(), compra.getDataCompra().format(DATA));
		return new ObjetoContestado(TipoObjetoContestado.COMPRA_CARTAO,
				compra.getIdentificador().orElseThrow().toString(), titular, descricao, compra.getValor(),
				compra.getDataCompra());
	}
}
