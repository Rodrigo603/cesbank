package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.contabancaria;

import br.com.cesbank.cesbank.aplicacao.cadastro.solicitacaoaberturaconta.spi.IAcessoCadastro;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.Cliente;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.ClienteIdentificador;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.Cpf;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.Endereco;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.QualificacaoCliente;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.RendaInformada;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.spi.IClienteRepositorio;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.spi.IVinculoAcessoCadastro;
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
  static final String TITULAR_COMPLETO = "15350946056";
  static final String NOME_COMPLETO = "Clara Demonstração Completa";
  static final String LOGIN_COMPLETO = "demo";
  static final String SENHA_COMPLETO = "Cesbank7x9q";
  private final IContaBancariaRepositorio contas;
  private final ILimitesContaRepositorio limites;
  private final IClienteRepositorio clientes;
  private final IReferenciasCadastrais referencias;
  private final IAcessoCadastro acessos;
  private final IVinculoAcessoCadastro vinculos;
  private final TransactionTemplate transacao;

  public ContasDemonstracao(
      IContaBancariaRepositorio contas,
      ILimitesContaRepositorio limites,
      IClienteRepositorio clientes,
      IReferenciasCadastrais referencias,
      IAcessoCadastro acessos,
      IVinculoAcessoCadastro vinculos,
      PlatformTransactionManager gerente) {
    this.contas = Objects.requireNonNull(contas);
    this.limites = Objects.requireNonNull(limites);
    this.clientes = Objects.requireNonNull(clientes);
    this.referencias = Objects.requireNonNull(referencias);
    this.acessos = Objects.requireNonNull(acessos);
    this.vinculos = Objects.requireNonNull(vinculos);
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
      transacao.executeWithoutResult(t -> cadastrar(TITULAR_DEMONSTRACAO, "Ulisses Demonstração",
          "ulisses@demonstracao.cesbank", "999990001"));
    } catch (RuntimeException erro) {
      LOG.warn("Cadastro do titular de demonstração não foi criado: {}", erro.getMessage());
    }
    try {
      transacao.executeWithoutResult(t -> criarClienteCompleto());
    } catch (RuntimeException erro) {
      LOG.warn("Cliente completo de demonstração não foi criado: {}", erro.getMessage());
    }
  }

  private void criarClienteCompleto() {
    var id = cadastrar(TITULAR_COMPLETO, NOME_COMPLETO, "clara@demonstracao.cesbank", "999990002");
    if (!vinculos.possuiCliente(id.toString())) acessos.criar(id, LOGIN_COMPLETO, SENHA_COMPLETO);
    criar(id.toString(), "4000000001", TipoConta.CACC, NOME_COMPLETO, TITULAR_COMPLETO, "10000.00");
    criar(id.toString(), "4000000002", TipoConta.SVGS, NOME_COMPLETO, TITULAR_COMPLETO, "2500.00");
    LOG.info("Cliente completo de demonstração disponível com o login {}", LOGIN_COMPLETO);
  }

  private ClienteIdentificador cadastrar(String documento, String nome, String email,
      String telefone) {
    var cpf = new Cpf(documento);
    if (clientes.existePorCpf(cpf, Optional.empty()))
      return clientes.buscarPorCpf(cpf).getIdentificador().orElseThrow();
    var ocupacao = referencias.vigentes().ocupacoes().iterator().next().codigo();
    return clientes.incluir(new Cliente(Optional.empty(), cpf, nome, Optional.empty(),
        LocalDate.of(1990, 1, 1), LocalDate.of(2026, 12, 1),
        new Endereco("Rua da Aurora, 10", "Boa Vista", "Recife", "PE", "50050000", "2611606"),
        List.of(
            new br.com.cesbank.cesbank.dominio.cadastro.cliente.Contato(
                "EMAIL", "EMAIL", "", email, true),
            new br.com.cesbank.cesbank.dominio.cadastro.cliente.Contato(
                "TELEFONE", "MOVEL", "81", telefone, true)),
        new QualificacaoCliente(ocupacao, new RendaInformada(new BigDecimal("8000.00"), "MENSAL",
            LocalDate.of(2026, 12, 1), Optional.empty())))).getIdentificador().orElseThrow();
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
