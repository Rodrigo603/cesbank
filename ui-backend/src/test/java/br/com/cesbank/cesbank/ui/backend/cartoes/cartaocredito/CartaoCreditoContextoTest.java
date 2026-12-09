package br.com.cesbank.cesbank.ui.backend.cartoes.cartaocredito;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import br.com.cesbank.cesbank.aplicacao.cartoes.cartaocredito.CartaoCreditoAplicacaoServico;
import br.com.cesbank.cesbank.aplicacao.cartoes.cartaocredito.CartaoCreditoAplicacaoServico.Acao;
import br.com.cesbank.cesbank.aplicacao.cartoes.cartaocredito.CartaoCreditoConsulta;
import br.com.cesbank.cesbank.aplicacao.cartoes.cartaocredito.spi.ICartaoCreditoAplicacaoRepositorio;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.*;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.spi.IClienteRepositorio;
import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.AutorizacaoCompra.Canal;
import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.AutorizacaoCompraIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.spi.ICartaoCreditoRepositorio;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.CompraCartao;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.spi.ICompraCartaoRepositorio;
import br.com.cesbank.cesbank.dominio.cartoes.cartaovirtual.CartaoVirtualIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IContaBancariaRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.spi.ILancamentoContaRepositorio;
import br.com.cesbank.cesbank.dominio.spi.IRelogio;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:f010-contexto;DB_CLOSE_DELAY=-1",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "cesbank.cartao.renovacao-cron=-",
    "cesbank.agendamentos.ativo=false"
})
class CartaoCreditoContextoTest {
    @Autowired private CartaoCreditoAplicacaoServico aplicacao;
    @Autowired private CartaoCreditoControlador controlador;
    @Autowired private ICartaoCreditoAplicacaoRepositorio pesquisa;
    @Autowired private ICartaoCreditoRepositorio cartoes;
    @Autowired private ICompraCartaoRepositorio comprasF11;
    @Autowired private IRelogio relogio;
    @Autowired private IClienteRepositorio clientes;
    @Autowired private IContaBancariaRepositorio contas;
    @Autowired private ILancamentoContaRepositorio lancamentos;

    @Test
    void emiteUmaVezEConfirmaReservaAposCancelamento() throws Exception {
        assertNotNull(controlador);
        var hoje = LocalDate.now(java.time.ZoneId.of("America/Fortaleza"));
        var cliente = clientes.incluir(new Cliente(Optional.empty(), new Cpf("11144477735"), "Maria Teste",
                Optional.empty(), LocalDate.of(1999, 4, 12), hoje.minusDays(50),
                new Endereco("Rua", "Centro", "Recife", "PE", "50000000", "2611606"),
                List.of(new Contato("TELEFONE", "MOVEL", "81", "999998888", true),
                        new Contato("EMAIL", "EMAIL", "", "maria@example.test", true)),
                new QualificacaoCliente("Estudante", new RendaInformada(new BigDecimal("3000.00"),
                        "MENSAL", hoje.minusDays(55), Optional.empty()))));
        var identificadorCliente = cliente.getIdentificador().orElseThrow().toString();
        var titular = "maria-f010";
        var conta = contas.incluir(new ContaBancaria(Optional.empty(), identificadorCliente,
                DadosBancarios.cesbank("1", "901"), TipoConta.CACC, new Titular("Maria Teste", "11144477735"),
                true, Dinheiro.reais("1800.00"), Dinheiro.reais("0.00"), LimitesTransferencia.maximos(),
                Optional.empty()));
        var contaId = conta.getIdentificador().orElseThrow();
        lancamentos.incluir(new LancamentoConta(Optional.empty(), contaId, NaturezaLancamento.CREDITO, TipoLancamento.PIX,
                Dinheiro.reais("1000.00"), Instant.now().minus(10, ChronoUnit.DAYS), "f010", "Crédito de teste"));

        var contaTexto = contaId.toString();
        assertEquals(contaTexto, aplicacao.painel(titular, identificadorCliente).contas().getFirst().identificador());
        assertEquals(new BigDecimal("2000.00"), aplicacao.analisar(identificadorCliente, contaTexto).limite());

        var largada = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var primeira = executor.submit(() -> emitirEmParalelo(largada, titular, identificadorCliente, contaTexto));
            var segunda = executor.submit(() -> emitirEmParalelo(largada, titular, identificadorCliente, contaTexto));
            largada.countDown();
            assertEquals(Set.of("EMITIDO", "DUPLICADO"),
                    Set.of(primeira.get(10, TimeUnit.SECONDS), segunda.get(10, TimeUnit.SECONDS)));
        }
        var emitido = aplicacao.painel(titular, identificadorCliente).cartoes().getFirst();
        assertEquals("INATIVO", emitido.situacao());
        assertEquals(1, aplicacao.painel(titular, identificadorCliente).cartoes().size());
        var id = new CartaoCreditoIdentificador(emitido.identificador());
        assertTrue(cartoes.listarIdentificadores().contains(id));
        assertEquals(titular, cartoes.buscarPorIdentificador(id).getTitular());
        assertThrows(NoSuchElementException.class, () -> aplicacao.visualizar("999", id));
        var consulta = new CartaoCreditoConsulta(Optional.empty(), Optional.empty(), Optional.empty(), Optional.of(1));
        var pagina = pesquisa.pesquisar(consulta.paraTitular(titular));
        assertEquals(1, pagina.getTotal());
        assertEquals(id.toString(), pagina.getProjecoes().getFirst().identificador());
        assertTrue(pesquisa.pesquisar(consulta.paraTitular("999")).getProjecoes().isEmpty());
        assertTrue(pesquisa.pesquisar(consulta).getProjecoes().isEmpty());

        assertEquals("ATIVO", aplicacao.ativar(titular, identificadorCliente, id, "3816").situacao());
        var comVirtual = aplicacao.criarVirtual(titular, id);
        var virtual = new CartaoVirtualIdentificador(comVirtual.virtuais().getFirst().identificador());
        assertThrows(IllegalArgumentException.class, () -> aplicacao.autorizar(titular, id,
                new BigDecimal("100.00"), Canal.PRESENCIAL, Optional.of(virtual), Optional.empty()));
        var reservado = aplicacao.autorizar(titular, id, new BigDecimal("250.00"), Canal.APROXIMACAO,
                Optional.empty(), Optional.of("3816"));
        assertEquals("1750.00", reservado.limiteDisponivel());
        assertEquals("RESERVADA", reservado.compras().getFirst().situacao());

        assertEquals("CANCELADO", aplicacao.mudarSituacao(titular, id, Acao.CANCELAR).situacao());
        var compra = new AutorizacaoCompraIdentificador(reservado.compras().getFirst().identificador());
        var confirmada = aplicacao.confirmar(titular, id, compra);
        assertEquals("CONFIRMADA", confirmada.compras().getFirst().situacao());
        assertEquals("1750.00", confirmada.limiteDisponivel());
        var novo = aplicacao.emitir(titular, identificadorCliente, contaTexto);
        assertEquals("INATIVO", novo.situacao());
        var novoId = new CartaoCreditoIdentificador(novo.identificador());
        aplicacao.ativar(titular, identificadorCliente, novoId, "3816");
        comprasF11.incluir(CompraCartao.realizar(novoId,
                new AutorizacaoCompraIdentificador(UUID.randomUUID().toString()), "Compra da F11",
                new BigDecimal("100.00"), 1, BigDecimal.ZERO, Canal.PRESENCIAL, relogio.hoje()));
        assertTrue(cartoes.listarIdentificadores().contains(novoId));
        assertEquals("1900.00", aplicacao.visualizar(titular, novoId).limiteDisponivel());

        var novaReserva = aplicacao.autorizar(titular, novoId, new BigDecimal("100.00"), Canal.PRESENCIAL,
                Optional.empty(), Optional.empty());
        assertEquals("1800.00", novaReserva.limiteDisponivel());
        var novaAutorizacao = new AutorizacaoCompraIdentificador(novaReserva.compras().getFirst().identificador());
        var faturavel = aplicacao.confirmarAvista(titular, novoId, novaAutorizacao, "Loja integrada");
        assertEquals("1800.00", faturavel.limiteDisponivel());
        assertEquals("CONFIRMADA", faturavel.compras().getFirst().situacao());
        assertTrue(comprasF11.listarAutorizacoesDoCartao(novoId).contains(novaAutorizacao));
    }

    private String emitirEmParalelo(CountDownLatch largada, String titular, String cliente, String conta)
            throws InterruptedException {
        largada.await();
        try {
            aplicacao.emitir(titular, cliente, conta);
            return "EMITIDO";
        } catch (IllegalStateException erro) {
            assertTrue(erro.getMessage().contains("cartão físico anterior"));
            return "DUPLICADO";
        }
    }
}
