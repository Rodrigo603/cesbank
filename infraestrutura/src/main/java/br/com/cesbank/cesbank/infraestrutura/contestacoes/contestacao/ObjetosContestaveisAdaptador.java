package br.com.cesbank.cesbank.infraestrutura.contestacoes.contestacao;

import java.time.format.DateTimeFormatter;
import java.util.Objects;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import br.com.cesbank.cesbank.dominio.cadastro.cliente.spi.IVinculoAcessoCadastro;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.spi.ICartaoCreditoRepositorio;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.CompraCartao;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.CompraCartaoIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.spi.ICompraCartaoRepositorio;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.ObjetoContestado;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.TipoObjetoContestado;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.spi.IObjetosContestaveis;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.FormaDestino;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.IdentificadorPontaAPonta;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.SituacaoTransacao;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.Transferencia;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.spi.ITransferenciaRepositorio;
import br.com.cesbank.cesbank.dominio.spi.IRelogio;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;

/**
 * Traduz uma compra do cartão (F011) ou uma transferência efetivada da conta (F002) no objeto que a
 * contestação entende. O titular da transferência é o cliente que pagou, expresso pelo login quando ele é o
 * usuário da sessão, porque é pelo login que a contestação identifica o cliente.
 */
@Component
public class ObjetosContestaveisAdaptador implements IObjetosContestaveis {
	private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

	private final ICompraCartaoRepositorio compraCartaoRepositorio;
	private final ICartaoCreditoRepositorio cartaoCreditoRepositorio;
	private final ITransferenciaRepositorio transferenciaRepositorio;
	private final Optional<ISegurancaServico> seguranca;
	private final ClienteOperacional clientes;

	public ObjetosContestaveisAdaptador(ICompraCartaoRepositorio compraCartaoRepositorio,
			ICartaoCreditoRepositorio cartaoCreditoRepositorio, ITransferenciaRepositorio transferenciaRepositorio) {
		this(compraCartaoRepositorio, cartaoCreditoRepositorio, transferenciaRepositorio, Optional.empty(),
				Optional.empty());
	}

	@Autowired
	public ObjetosContestaveisAdaptador(ICompraCartaoRepositorio compraCartaoRepositorio,
			ICartaoCreditoRepositorio cartaoCreditoRepositorio, ITransferenciaRepositorio transferenciaRepositorio,
			Optional<ISegurancaServico> seguranca, Optional<IVinculoAcessoCadastro> vinculos) {
		this.compraCartaoRepositorio = Objects.requireNonNull(compraCartaoRepositorio);
		this.cartaoCreditoRepositorio = Objects.requireNonNull(cartaoCreditoRepositorio);
		this.transferenciaRepositorio = Objects.requireNonNull(transferenciaRepositorio);
		this.seguranca = Objects.requireNonNull(seguranca);
		this.clientes = new ClienteOperacional(vinculos);
	}

	@Override
	public Optional<ObjetoContestado> buscar(TipoObjetoContestado tipo, String referencia) {
		Objects.requireNonNull(tipo);
		Objects.requireNonNull(referencia);
		return switch (tipo) {
		case COMPRA_CARTAO -> buscarCompra(referencia);
		case TRANSACAO_CONTA -> buscarTransferencia(referencia);
		};
	}

	private Optional<ObjetoContestado> buscarCompra(String referencia) {
		var identificador = new CompraCartaoIdentificador(referencia);
		if (!compraCartaoRepositorio.existePorIdentificador(identificador)) {
			return Optional.empty();
		}
		return Optional.of(paraObjeto(compraCartaoRepositorio.buscarPorIdentificador(identificador)));
	}

	private Optional<ObjetoContestado> buscarTransferencia(String referencia) {
		IdentificadorPontaAPonta identificador;
		try {
			identificador = new IdentificadorPontaAPonta(referencia);
		} catch (IllegalArgumentException formatoInvalido) {
			return Optional.empty();
		}
		if (!transferenciaRepositorio.existePorIdentificador(identificador)) {
			return Optional.empty();
		}
		var transferencia = transferenciaRepositorio.buscarPorIdentificador(identificador);
		return transferencia.getSituacao() == SituacaoTransacao.EFETIVADA ? Optional.of(paraObjeto(transferencia))
				: Optional.empty();
	}

	ObjetoContestado paraObjeto(Transferencia transferencia) {
		var data = transferencia.getCriadaEm().atZone(IRelogio.FUSO_HORARIO).toLocalDate();
		var forma = transferencia.getDestino().forma() == FormaDestino.CHAVE_PIX ? "Pix" : "Transferência";
		var recebedor = transferencia.getComprovante().map(c -> c.recebedor().nome()).orElse("conta de destino");
		var descricao = "%s para %s em %s".formatted(forma, recebedor, data.format(DATA));
		if (descricao.length() > ObjetoContestado.DESCRICAO_TAMANHO) {
			descricao = descricao.substring(0, ObjetoContestado.DESCRICAO_TAMANHO);
		}
		var pagador = transferencia.getCliente();
		var titular = seguranca.map(ISegurancaServico::getUsuario)
				.filter(login -> clientes.doLogin(login).equals(pagador)).orElse(pagador);
		return new ObjetoContestado(TipoObjetoContestado.TRANSACAO_CONTA,
				transferencia.getIdentificador().orElseThrow().toString(), titular, descricao,
				transferencia.getValor().valor(), data);
	}

	ObjetoContestado paraObjeto(CompraCartao compra) {
		var titular = cartaoCreditoRepositorio.buscarPorIdentificador(compra.getCartaoCredito()).getTitular();
		var descricao = "%s em %s".formatted(compra.getEstabelecimento(), compra.getDataCompra().format(DATA));
		return new ObjetoContestado(TipoObjetoContestado.COMPRA_CARTAO,
				compra.getIdentificador().orElseThrow().toString(), titular, descricao, compra.getValor(),
				compra.getDataCompra());
	}
}
