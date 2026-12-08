package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.contabancaria;

import br.com.cesbank.cesbank.aplicacao.cadastro.solicitacaoaberturaconta.spi.IAberturaContaIntegracao;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.ClienteIdentificador;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.spi.IClienteRepositorio;
import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.TipoContaSolicitada;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.spi.ILimitesContaRepositorio;
import java.math.RoundingMode;
import java.util.Objects;
import org.springframework.stereotype.Component;

@Component
public class AberturaContaAdaptador implements IAberturaContaIntegracao {
  private final ContaBancariaServico contas;
  private final IClienteRepositorio clientes;
  private final ILimitesContaRepositorio limitesConta;

  public AberturaContaAdaptador(
      ContaBancariaServico contas,
      IClienteRepositorio clientes,
      ILimitesContaRepositorio limitesConta) {
    this.contas = Objects.requireNonNull(contas);
    this.clientes = Objects.requireNonNull(clientes);
    this.limitesConta = Objects.requireNonNull(limitesConta);
  }

  public static TipoConta tipoOperacional(TipoContaSolicitada tipo) {
    return switch (Objects.requireNonNull(tipo)) {
      case CONTA_DEPOSITO_A_VISTA -> TipoConta.CACC;
      case CONTA_POUPANCA -> TipoConta.SVGS;
      case CONTA_PAGAMENTO_PRE_PAGA -> TipoConta.TRAN;
    };
  }

  @Override
  public String abrir(Pedido pedido) {
    Objects.requireNonNull(pedido);
    var cliente = clientes.buscarPorIdentificador(new ClienteIdentificador(pedido.cliente()));
    var limites = pedido.limites();
    var conta =
        contas.abrir(
            pedido.referencia(),
            pedido.cliente(),
            tipoOperacional(pedido.tipo()),
            new Titular(cliente.nomeExibido(), cliente.getCpf().toString()),
            LimitesTransferencia.limitadosAosTetos(
                limites.diario(), limites.porTransacao(), limites.noturno()));
    LimitesContaIniciais.garantir(
        limitesConta,
        conta,
        new Dinheiro(
            limites.saque().setScale(Dinheiro.CASAS_DECIMAIS, RoundingMode.DOWN), Dinheiro.REAL));
    return conta.getIdentificador().orElseThrow().toString();
  }
}
