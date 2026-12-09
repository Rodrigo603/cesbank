package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.contabancaria;

import br.com.cesbank.cesbank.dominio.cadastro.cliente.Cliente;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.Cpf;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.Endereco;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.QualificacaoCliente;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.RendaInformada;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.spi.IClienteRepositorio;
import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.spi.IReferenciasCadastrais;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IContaBancariaRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.spi.ILimitesContaRepositorio;
import java.math.BigDecimal;
import java.time.LocalDate;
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
  static final String TITULAR_DEMONSTRACAO = "52998224725";
  private final IContaBancariaRepositorio contas;
  private final ILimitesContaRepositorio limites;
  private final IClienteRepositorio clientes;
  private final IReferenciasCadastrais referencias;
  private final TransactionTemplate transacao;

  public ContasDemonstracao(
      IContaBancariaRepositorio contas,
      ILimitesContaRepositorio limites,
      IClienteRepositorio clientes,
      IReferenciasCadastrais referencias,
      PlatformTransactionManager gerente) {
    this.contas = Objects.requireNonNull(contas);
    this.limites = Objects.requireNonNull(limites);
    this.clientes = Objects.requireNonNull(clientes);
    this.referencias = Objects.requireNonNull(referencias);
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
    try {
      transacao.executeWithoutResult(t -> cadastrarTitular(TITULAR_DEMONSTRACAO));
    } catch (RuntimeException erro) {
      LOG.warn("Cadastro do titular de demonstração não foi criado: {}", erro.getMessage());
    }
  }

  private void cadastrarTitular(String documento) {
    var cpf = new Cpf(documento);
    if (clientes.existePorCpf(cpf, Optional.empty())) return;
    var ocupacao = referencias.vigentes().ocupacoes().iterator().next().codigo();
    clientes.incluir(new Cliente(Optional.empty(), cpf, "Ulisses Demonstração", Optional.empty(),
        LocalDate.of(1990, 1, 1), LocalDate.of(2026, 12, 1),
        new Endereco("Rua da Aurora, 10", "Boa Vista", "Recife", "PE", "50050000", "2611606"),
        List.of(
            new br.com.cesbank.cesbank.dominio.cadastro.cliente.Contato(
                "EMAIL", "EMAIL", "", "ulisses@demonstracao.cesbank", true),
            new br.com.cesbank.cesbank.dominio.cadastro.cliente.Contato(
                "TELEFONE", "MOVEL", "81", "999990001", true)),
        new QualificacaoCliente(ocupacao, new RendaInformada(new BigDecimal("8000.00"), "MENSAL",
            LocalDate.of(2026, 12, 1), Optional.empty()))));
    LOG.info("Cadastro de demonstração criado para o titular das contas do cliente u");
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
