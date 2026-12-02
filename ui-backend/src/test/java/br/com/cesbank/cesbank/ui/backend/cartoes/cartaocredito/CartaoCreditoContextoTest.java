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
import br.com.cesbank.cesbank.dominio.cartoes.cartaovirtual.CartaoVirtualIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IContaBancariaRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.spi.ILancamentoContaRepositorio;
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
    @Autowired private IClienteRepositorio clientes;
    @Autowired private IContaBancariaRepositorio contas;
    @Autowired private ILancamentoContaRepositorio lancamentos;

    @Test
    void emiteUmaVezEConfirmaReservaAposCancelamento() throws Exception {
        assertNotNull(controlador);
        var hoje = LocalDate.now(java.time.ZoneId.of("America/Fortaleza"));
        var cliente = clientes.incluir(new Cliente(Optional.empty(), new Cpf("52998224725"), "Maria Teste",
                Optional.empty(), LocalDate.of(1999, 4, 12), hoje.minusDays(50),
                new Endereco("Rua", "Centro", "Recife", "PE", "50000000", "2611606"),
                List.of(new Contato("TELEFONE", "MOVEL", "81", "999998888", true),
                        new Contato("EMAIL", "EMAIL", "", "maria@example.test", true)),
                new QualificacaoCliente("Estudante", new RendaInformada(new BigDecimal("3000.00"),
                        "MENSAL", hoje.minusDays(55), Optional.empty()))));
        var titular = cliente.getIdentificador().orElseThrow().toString();
        var conta = contas.incluir(new ContaBancaria(Optional.empty(), titular,
                DadosBancarios.cesbank("1", "901"), TipoConta.CACC, new Titular("Maria Teste", "52998224725"),
                true, Dinheiro.reais("1800.00"), Dinheiro.reais("0.00"), LimitesTransferencia.maximos()));
        var contaId = conta.getIdentificador().orElseThrow();
        lancamentos.incluir(new LancamentoConta(Optional.empty(), contaId, NaturezaLancamento.CREDITO, TipoLancamento.PIX,
                Dinheiro.reais("1000.00"), Instant.now().minus(10, ChronoUnit.DAYS), "f010", "Crédito de teste"));

        var contaTexto = contaId.toString();
        assertEquals(contaTexto, aplicacao.painel(titular).contas().getFirst().identificador());
        assertEquals(new BigDecimal("2000.00"), aplicacao.analisar(titular, contaTexto).limite());

        var largada = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var primeira = executor.submit(() -> emitirEmParalelo(largada, titular, contaTexto));
            var segunda = executor.submit(() -> emitirEmParalelo(largada, titular, contaTexto));
            largada.countDown();
            assertEquals(Set.of("EMITIDO", "DUPLICADO"),
                    Set.of(primeira.get(10, TimeUnit.SECONDS), segunda.get(10, TimeUnit.SECONDS)));
        }
        var emitido = aplicacao.painel(titular).cartoes().getFirst();
        assertEquals("INATIVO", emitido.situacao());
        assertEquals(1, aplicacao.painel(titular).cartoes().size());
        var id = new CartaoCreditoIdentificador(emitido.identificador());
        assertThrows(NoSuchElementException.class, () -> aplicacao.visualizar("999", id));
        var consulta = new CartaoCreditoConsulta(Optional.empty(), Optional.empty(), Optional.empty(), Optional.of(1));
        var pagina = pesquisa.pesquisar(consulta.paraTitular(titular));
        assertEquals(1, pagina.getTotal());
        assertEquals(id.toString(), pagina.getProjecoes().getFirst().identificador());
        assertTrue(pesquisa.pesquisar(consulta.paraTitular("999")).getProjecoes().isEmpty());
        assertTrue(pesquisa.pesquisar(consulta).getProjecoes().isEmpty());

        assertEquals("ATIVO", aplicacao.ativar(titular, id, "3816").situacao());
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
        assertEquals("INATIVO", aplicacao.emitir(titular, contaTexto).situacao());
    }

    private String emitirEmParalelo(CountDownLatch largada, String titular, String conta) throws InterruptedException {
        largada.await();
        try {
            aplicacao.emitir(titular, conta);
            return "EMITIDO";
        } catch (IllegalStateException erro) {
            assertTrue(erro.getMessage().contains("cartão físico anterior"));
            return "DUPLICADO";
        }
    }
}
