package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.contabancaria;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IContaBancariaRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.spi.ILimitesContaRepositorio;
import java.util.*;
import org.slf4j.*;
import org.springframework.boot.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Component
@Order(1)
@ConditionalOnProperty(name = "cesbank.demonstracao.ativa", havingValue = "true", matchIfMissing = true)
public class ContasDemonstracao implements ApplicationRunner {
  private static final Logger LOG = LoggerFactory.getLogger(ContasDemonstracao.class);
  static final Dinheiro SAQUE_DEMONSTRACAO = Dinheiro.reais("1000.00");
  private final IContaBancariaRepositorio contas;
  private final ILimitesContaRepositorio limites;
  private final TransactionTemplate transacao;

  public ContasDemonstracao(
      IContaBancariaRepositorio contas,
      ILimitesContaRepositorio limites,
      PlatformTransactionManager gerente) {
    this.contas = Objects.requireNonNull(contas);
    this.limites = Objects.requireNonNull(limites);
    this.transacao = new TransactionTemplate(Objects.requireNonNull(gerente));
  }

  @Override
  public void run(ApplicationArguments argumentos) {
    try {
      transacao.executeWithoutResult(
          t -> {
            criar("u", "1000000001", TipoConta.CACC, "Ulisses Demonstração", "52998224725", "10000.00");
            criar("u", "1000000002", TipoConta.SVGS, "Ulisses Demonstração", "52998224725", "2500.00");
            criar("a", "3000000001", TipoConta.CACC, "Ana Administradora", "11144477735", "1500.00");
            criar("maria", "2000000001", TipoConta.CACC, "Maria Souza de Oliveira", "12345678901", "300.00");
          });
    } catch (RuntimeException erro) {
      LOG.warn("Contas de demonstração não foram criadas: {}", erro.getMessage());
    }
  }

  private void criar(
      String cliente, String numero, TipoConta tipo, String nome, String cpf, String saldo) {
    var dados = DadosBancarios.cesbank(ContaBancaria.AGENCIA_PADRAO, numero);
    if (contas.existePorDadosBancarios(dados)) {
      LimitesContaIniciais.garantir(
          limites, contas.buscarPorDadosBancarios(dados), SAQUE_DEMONSTRACAO);
      return;
    }
    var conta =
        contas.incluir(
            new ContaBancaria(
                Optional.empty(),
                cliente,
                dados,
                tipo,
                new Titular(nome, cpf),
                true,
                Dinheiro.reais(saldo),
                Dinheiro.reais("0.00"),
                LimitesTransferencia.maximos(),
                Optional.empty()));
    LimitesContaIniciais.garantir(limites, conta, SAQUE_DEMONSTRACAO);
    LOG.info("Conta de demonstração {}/{} criada para o cliente {}", dados.agencia(), numero, cliente);
  }
}
