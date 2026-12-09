package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.contabancaria;

import br.com.cesbank.cesbank.aplicacao.cadastro.solicitacaoaberturaconta.spi.IAberturaContaIntegracao;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.ClienteIdentificador;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.spi.IClienteRepositorio;
import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.SubtipoContaSolicitada;
import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.TipoContaSolicitada;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.ClienteLimites;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.ValoresLimites;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.spi.ILimitesContaInicializacao;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.spi.ILimitesContaRepositorio;
import java.math.RoundingMode;
import java.util.NoSuchElementException;
import java.util.Objects;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AberturaContaAdaptador implements IAberturaContaIntegracao {
  public static final String CONTA_CONJUNTA_INDISPONIVEL =
      "Integração pendente: a abertura de conta conjunta ainda não é suportada pelas operações"
          + " bancárias, que mantêm um único titular por conta.";
  private final ContaBancariaServico contas;
  private final IClienteRepositorio clientes;
  private final ILimitesContaRepositorio limitesConta;
  private final ILimitesContaInicializacao inicializacao;

  public AberturaContaAdaptador(
      ContaBancariaServico contas,
      IClienteRepositorio clientes,
      ILimitesContaRepositorio limitesConta,
      ILimitesContaInicializacao inicializacao) {
    this.contas = Objects.requireNonNull(contas);
    this.clientes = Objects.requireNonNull(clientes);
    this.limitesConta = Objects.requireNonNull(limitesConta);
    this.inicializacao = Objects.requireNonNull(inicializacao);
  }

  public static TipoConta tipoOperacional(TipoContaSolicitada tipo) {
    return switch (Objects.requireNonNull(tipo)) {
      case CONTA_DEPOSITO_A_VISTA -> TipoConta.CACC;
      case CONTA_POUPANCA -> TipoConta.SVGS;
      case CONTA_PAGAMENTO_PRE_PAGA -> TipoConta.TRAN;
    };
  }

  public static void exigirSubtipoSuportado(SubtipoContaSolicitada subtipo) {
    Objects.requireNonNull(subtipo);
  }

  @Override
  @Transactional
  public String abrir(Pedido pedido) {
    Objects.requireNonNull(pedido);
    exigirSubtipoSuportado(pedido.subtipo());
    var cliente = clientes.buscarPorIdentificador(new ClienteIdentificador(pedido.cliente()));
    var limites = pedido.limites();
    var conta =
        contas.abrir(
            pedido.referencia(),
            pedido.cliente(),
            tipoOperacional(pedido.tipo()),
            new Titular(cliente.nomeExibido(), cliente.getCpf().toString()),
            LimitesTransferencia.limitadosAosTetos(
                limites.diario(), limites.porTransacao(), limites.noturno()),
            SubtipoConta.valueOf(pedido.subtipo().name()),pedido.titulares().stream().map(idTitular->{
              var c=clientes.buscarPorIdentificador(new ClienteIdentificador(idTitular));
              return new TitularConta(idTitular,new Titular(c.nomeExibido(),c.getCpf().toString()));
            }).toList());
    var id = conta.getIdentificador().orElseThrow();
    if (!possuiLimites(id)) {
      var vigentes = conta.getLimites();
      inicializacao.inicializar(
          id,
          new ClienteLimites(conta.getCliente()),
          new ValoresLimites(
              vigentes.diario(),
              vigentes.porTransacao(),
              vigentes.noturno(),
              new Dinheiro(
                  limites.saque().setScale(Dinheiro.CASAS_DECIMAIS, RoundingMode.DOWN),
                  Dinheiro.REAL)));
    }
    return id.toString();
  }

  private boolean possuiLimites(ContaBancariaIdentificador id) {
    try {
      limitesConta.buscarPorConta(id);
      return true;
    } catch (NoSuchElementException inexistente) {
      return false;
    }
  }
}
