package br.com.cesbank.cesbank.ui.backend.operacoesbancarias.contabancaria;

import static org.junit.jupiter.api.Assertions.*;

import br.com.cesbank.cesbank.aplicacao.cadastro.solicitacaoaberturaconta.spi.IAberturaContaIntegracao;
import br.com.cesbank.cesbank.aplicacao.cadastro.solicitacaoaberturaconta.spi.IAberturaContaIntegracao.Pedido;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.*;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.spi.IClienteRepositorio;
import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.SubtipoContaSolicitada;
import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.TipoContaSolicitada;
import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.spi.IReferenciasCadastrais;
import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.spi.IReferenciasCadastrais.LimitesIniciais;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.ContaBancariaIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.LimitesTransferencia;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IContaBancariaRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.ClienteLimites;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.spi.ILimitesContaRepositorio;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest(
    properties = {
      "spring.datasource.url=jdbc:h2:mem:f002-abertura-f7;DB_CLOSE_DELAY=-1",
      "spring.datasource.username=sa",
      "spring.datasource.password=",
      "spring.jpa.hibernate.ddl-auto=create-drop",
      "cesbank.agendamentos.ativo=false"
    })
class AberturaContaLimitesF7ContextoTest {
  @Autowired IAberturaContaIntegracao abertura;
  @Autowired IClienteRepositorio clientes;
  @Autowired IReferenciasCadastrais referencias;
  @Autowired IContaBancariaRepositorio contas;
  @Autowired ILimitesContaRepositorio limites;
  @Autowired PlatformTransactionManager gerenciador;

  <T> T emTransacao(Supplier<T> acao) {
    return new TransactionTemplate(gerenciador).execute(estado -> acao.get());
  }

  QualificacaoCliente qualificacao() {
    var ocupacao = referencias.vigentes().ocupacoes().iterator().next().codigo();
    return new QualificacaoCliente(
        ocupacao,
        new RendaInformada(
            new BigDecimal("5000.00"), "MENSAL", LocalDate.of(2026, 12, 1), Optional.empty()));
  }

  String cadastrar(String cpf, QualificacaoCliente qualificacao) {
    var cliente =
        new Cliente(
            Optional.empty(),
            new Cpf(cpf),
            "Ulisses Abertura",
            Optional.empty(),
            LocalDate.of(1990, 1, 1),
            LocalDate.of(2026, 12, 8),
            new Endereco("Rua da Aurora, 10", "Boa Vista", "Recife", "PE", "50050000", "2611606"),
            List.of(
                new Contato("EMAIL", "EMAIL", "", "ulisses.abertura@exemplo.com", true),
                new Contato("TELEFONE", "MOVEL", "81", "999998888", true)),
            qualificacao);
    return emTransacao(() -> clientes.incluir(cliente)).getIdentificador().orElseThrow().toString();
  }

  Pedido pedido(String referencia, String cliente, QualificacaoCliente q, LimitesIniciais l) {
    return new Pedido(
        referencia,
        cliente,
        TipoContaSolicitada.CONTA_DEPOSITO_A_VISTA,
        SubtipoContaSolicitada.INDIVIDUAL,
        q,
        l,
        BigDecimal.ZERO);
  }

  @Test
  void aberturaCriaOsLimitesDaF7ConferidosComOsTetosDaQualificacao() {
    var q = qualificacao();
    var cliente = cadastrar("52998224725", q);
    var politica = referencias.limitesPara(q);
    var referencia = UUID.randomUUID().toString();

    var conta = emTransacao(() -> abertura.abrir(pedido(referencia, cliente, q, politica)));
    var repetida = emTransacao(() -> abertura.abrir(pedido(referencia, cliente, q, politica)));

    assertEquals(conta, repetida);
    var registro = emTransacao(() -> limites.buscarPorConta(new ContaBancariaIdentificador(conta)));
    assertEquals(new ClienteLimites(cliente), registro.getCliente());
    var esperados =
        LimitesTransferencia.limitadosAosTetos(
            politica.diario(), politica.porTransacao(), politica.noturno());
    var vigentes = registro.getValoresVigentes();
    assertEquals(esperados.diario(), vigentes.diario());
    assertEquals(esperados.porTransacao(), vigentes.porTransacao());
    assertEquals(esperados.noturno(), vigentes.noturno());
    assertEquals(new Dinheiro(politica.saque(), Dinheiro.REAL), vigentes.saque());
  }

  @Test
  void saqueAcimaDoTetoDaQualificacaoDesfazAAbertura() {
    var q = qualificacao();
    var cliente = cadastrar("11144477735", q);
    var politica = referencias.limitesPara(q);
    var acima =
        new LimitesIniciais(
            politica.diario(),
            politica.noturno(),
            politica.porTransacao(),
            politica.saque().add(new BigDecimal("0.01")));
    var referencia = UUID.randomUUID().toString();

    var erro =
        assertThrows(
            IllegalArgumentException.class,
            () -> emTransacao(() -> abertura.abrir(pedido(referencia, cliente, q, acima))));

    assertTrue(erro.getMessage().contains("saque"));
    assertFalse(emTransacao(() -> contas.existePorReferenciaAbertura(referencia)));
  }
}
