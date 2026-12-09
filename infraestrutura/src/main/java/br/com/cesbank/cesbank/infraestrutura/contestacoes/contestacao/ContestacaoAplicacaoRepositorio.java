package br.com.cesbank.cesbank.infraestrutura.contestacoes.contestacao;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import br.com.cesbank.cesbank.aplicacao.contestacoes.contestacao.ContestacaoConsulta;
import br.com.cesbank.cesbank.aplicacao.contestacoes.contestacao.ContestacaoOrdenacao;
import br.com.cesbank.cesbank.aplicacao.contestacoes.contestacao.ContestacaoProjecao;
import br.com.cesbank.cesbank.aplicacao.contestacoes.contestacao.NotificacaoCliente;
import br.com.cesbank.cesbank.aplicacao.contestacoes.contestacao.TransacaoContestavel;
import br.com.cesbank.cesbank.aplicacao.contestacoes.contestacao.spi.IContestacaoAplicacaoRepositorio;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.spi.IVinculoAcessoCadastro;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.FormaDestino;
import br.com.cesbank.cesbank.dominio.spi.IRelogio;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.ObjetoContestado;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.TipoObjetoContestado;
import br.com.cesbank.cesbank.infraestrutura.cartoes.compracartao.CompraCartaoJpa;
import br.com.cesbank.cesbank.infraestrutura.cartoes.compracartao.ICompraCartaoRepositorioJpa;

import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoAplicacaoRepositorioAbstrato;

public class ContestacaoAplicacaoRepositorio
		extends AgregadoAplicacaoRepositorioAbstrato<ContestacaoProjecao, ContestacaoOrdenacao, ContestacaoConsulta>
		implements IContestacaoAplicacaoRepositorio {
	private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

	private final IContestacaoRepositorioJpa repositorioJpa;
	private final INotificacaoClienteRepositorioJpa notificacaoRepositorioJpa;
	private final ICompraCartaoRepositorioJpa compraCartaoRepositorioJpa;
	private final ContestacaoRepositorio repositorio;
	private final ClienteOperacional clientes;

	public ContestacaoAplicacaoRepositorio(IContestacaoRepositorioJpa repositorioJpa,
			INotificacaoClienteRepositorioJpa notificacaoRepositorioJpa,
			ICompraCartaoRepositorioJpa compraCartaoRepositorioJpa) {
		this(repositorioJpa, notificacaoRepositorioJpa, compraCartaoRepositorioJpa, Optional.empty());
	}

	@Autowired
	public ContestacaoAplicacaoRepositorio(IContestacaoRepositorioJpa repositorioJpa,
			INotificacaoClienteRepositorioJpa notificacaoRepositorioJpa,
			ICompraCartaoRepositorioJpa compraCartaoRepositorioJpa, Optional<IVinculoAcessoCadastro> vinculos) {
		this.clientes = new ClienteOperacional(vinculos);
		this.repositorioJpa = Objects.requireNonNull(repositorioJpa);
		this.notificacaoRepositorioJpa = Objects.requireNonNull(notificacaoRepositorioJpa);
		this.compraCartaoRepositorioJpa = Objects.requireNonNull(compraCartaoRepositorioJpa);
		this.repositorio = new ContestacaoRepositorio(repositorioJpa);
	}

	/** O histórico é uma coleção: cada entidade vira projeção pelo agregado. */
	@Override
	protected Page<ContestacaoProjecao> pesquisar(ContestacaoConsulta consulta, Pageable pageable) {
		Objects.requireNonNull(consulta);
		Objects.requireNonNull(pageable);
		return repositorioJpa.pesquisar(consulta.getCliente().orElse(null), pageable)
				.map(entidade -> new ContestacaoProjecao(repositorio.paraAgregado(entidade)));
	}

	@Override
	protected String paraPropriedadeOrdenacao(ContestacaoOrdenacao ordenacao) {
		Objects.requireNonNull(ordenacao);
		return switch (ordenacao) {
		case ABERTA_EM -> "abertaEm";
		case PRAZO_RESPOSTA -> "prazoResposta";
		};
	}

	@Override
	public List<NotificacaoCliente> listarNotificacoes(String cliente) {
		Objects.requireNonNull(cliente);
		return notificacaoRepositorioJpa.findTop20ByClienteOrderByMomentoDescIdentificadorDesc(cliente).stream()
				.map(n -> new NotificacaoCliente(n.getMensagem(), n.getMomento())).toList();
	}

	@Override
	public List<TransacaoContestavel> listarComprasContestaveis(String cliente, LocalDate desde) {
		Objects.requireNonNull(cliente);
		Objects.requireNonNull(desde);
		return compraCartaoRepositorioJpa.listarPorTitularDesde(cliente, desde).stream()
				.map(compra -> paraContestavel(cliente, compra)).toList();
	}

	private TransacaoContestavel paraContestavel(String cliente, CompraCartaoJpa compra) {
		var referencia = Objects.requireNonNull(compra.getIdentificador()).toString();
		var objeto = new ObjetoContestado(TipoObjetoContestado.COMPRA_CARTAO, referencia, cliente,
				"%s em %s".formatted(compra.getEstabelecimento(), compra.getDataCompra().format(DATA)),
				compra.getValor(), compra.getDataCompra());
		var emAberto = repositorioJpa.buscarEmAberto(TipoObjetoContestado.COMPRA_CARTAO, referencia)
				.map(ContestacaoJpa::getProtocolo).orElse(null);
		return new TransacaoContestavel(objeto, emAberto);
	}

	@Override
	public List<TransacaoContestavel> listarTransacoesContestaveis(String cliente, LocalDate desde) {
		Objects.requireNonNull(cliente);
		Objects.requireNonNull(desde);
		var instante = desde.atStartOfDay(IRelogio.FUSO_HORARIO).toInstant();
		return repositorioJpa.listarTransferenciasContestaveis(clientes.doLogin(cliente), instante).stream()
				.map(t -> paraContestavel(cliente, t)).toList();
	}

	private TransacaoContestavel paraContestavel(String cliente, TransferenciaContestavelJpa transferencia) {
		var data = transferencia.criadaEm().atZone(IRelogio.FUSO_HORARIO).toLocalDate();
		var forma = transferencia.forma() == FormaDestino.CHAVE_PIX ? "Pix" : "Transferência";
		var recebedor = Objects.requireNonNullElse(transferencia.recebedor(), "conta de destino");
		var descricao = "%s para %s em %s".formatted(forma, recebedor, data.format(DATA));
		if (descricao.length() > ObjetoContestado.DESCRICAO_TAMANHO) {
			descricao = descricao.substring(0, ObjetoContestado.DESCRICAO_TAMANHO);
		}
		var objeto = new ObjetoContestado(TipoObjetoContestado.TRANSACAO_CONTA, transferencia.identificador(), cliente,
				descricao, transferencia.valor(), data);
		var emAberto = repositorioJpa.buscarEmAberto(TipoObjetoContestado.TRANSACAO_CONTA, transferencia.identificador())
				.map(ContestacaoJpa::getProtocolo).orElse(null);
		return new TransacaoContestavel(objeto, emAberto);
	}
}
