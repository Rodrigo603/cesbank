package br.com.cesbank.cesbank.ui.backend.operacoesbancarias.boleto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mockStatic;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.WebApplicationContext;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.spi.IBoletoRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.spi.IRegistroCobrancaBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.DadosBancarios;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IContaBancariaRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.LancamentoConta;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.NaturezaLancamento;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.spi.ILancamentoContaRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.TransferenciaServico;
import dev.sauloaraujo.d5.framework.dominio.spi.NaoAutorizadoExcecao;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:f003-registro;DB_CLOSE_DELAY=-1",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "cesbank.agendamentos.ativo=false",
    "cesbank.boleto.registro-arquivo=file:../docs/operacoesbancarias/funcionalidades/F003-catalogo-demonstracao.csv"
})
class RegistroCobrancaBoletoContextoTest {
    private static final String API = "/backend/operacoesbancarias/boleto";
    private static final BoletoIdentificador TITULO =
            new BoletoIdentificador("31000000-0000-4000-8000-000000000001");

    @Autowired WebApplicationContext contexto;
    @Autowired IRegistroCobrancaBoleto registro;
    @Autowired IBoletoRepositorio boletos;
    @Autowired IContaBancariaRepositorio contas;
    @Autowired ILancamentoContaRepositorio lancamentos;
    @Autowired TransferenciaServico transferencias;
    @Autowired PlatformTransactionManager gerenciador;

    @Test
    void consultaTitulosEVerificaOsPapeisDoRegistro() {
        assertEquals(List.of(TITULO,
                new BoletoIdentificador("31000000-0000-4000-8000-000000000011"),
                new BoletoIdentificador("31000000-0000-4000-8000-000000000012")), registro.listarVinculados("u"));
        assertTrue(registro.listarVinculados("maria").isEmpty());
        registro.validarPagador(TITULO, "u");
        registro.validarBeneficiario(TITULO, "maria");
        assertThrows(NaoAutorizadoExcecao.class, () -> registro.validarPagador(TITULO, "maria"));
        assertThrows(NaoAutorizadoExcecao.class, () -> registro.validarBeneficiario(TITULO, "u"));
        assertThrows(NoSuchElementException.class, () -> registro.consultarCondicoes(
                new BoletoIdentificador("31000000-0000-4000-8000-000000000099")));
    }

    @Test
    void pagaComContaDemonstracaoUmaVezEConsomeLimiteDiario() throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
        var conta = contas.buscarPorDadosBancarios(DadosBancarios.cesbank("0001", "1000000001"));
        var contaId = conta.getIdentificador().orElseThrow();
        var antes = conta.getSaldo();
        var valor = Dinheiro.reais("100.00");
        var pertoDoTeto = Dinheiro.reais("19950.00");
        var instante = Instant.parse("2026-12-08T13:00:00Z");
        var transacao = new TransactionTemplate(gerenciador);

        try (var relogio = mockStatic(Instant.class, CALLS_REAL_METHODS)) {
            relogio.when(Instant::now).thenReturn(instante);
            transacao.executeWithoutResult(estado ->
                    assertTrue(transferencias.avaliarDebitoDiario(conta, pertoDoTeto, instante).isEmpty()));
            var previa = mvc.perform(get(API + "/" + TITULO + "/confirmacao").with(httpBasic("u", "u")))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.total").value("100.00"))
                    .andReturn().getResponse().getContentAsString();
            var requisicao = UUID.randomUUID();
            var formato = "{\"requisicao\":\"%s\",\"conta\":\"%s\",\"previa\":%s}";
            var url = API + "/" + TITULO + "/confirmar";
            mvc.perform(post(url).with(httpBasic("u", "u")).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                    .content(formato.formatted(requisicao, "99999999", previa))).andExpect(status().isNotFound());
            assertEquals(antes, contas.buscarPorIdentificador(contaId).getSaldo());
            assertFalse(boletos.buscarPorIdentificador(TITULO).getPagamento().isPresent());

            var corpo = formato.formatted(requisicao, contaId, previa);
            mvc.perform(post(url).with(httpBasic("u", "u")).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                    .content(corpo)).andExpect(status().isOk()).andExpect(jsonPath("$.situacao").value("LIQUIDADO"));
            mvc.perform(post(url).with(httpBasic("u", "u")).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                    .content(corpo)).andExpect(status().isConflict());

            var atual = contas.buscarPorIdentificador(contaId);
            assertEquals(antes.subtrair(valor), atual.getSaldo());
            transacao.executeWithoutResult(estado ->
                    assertTrue(transferencias.avaliarDebitoDiario(atual, pertoDoTeto, instante).isPresent()));
            var pagamento = boletos.buscarPorIdentificador(TITULO).getPagamento().orElseThrow();
            var referencia = LancamentoConta.PREFIXO_REFERENCIA_BOLETO + pagamento;
            var idLancamento = lancamentos.identificarPorReferencia(contaId, NaturezaLancamento.DEBITO, referencia);
            assertEquals("Pagamento de boleto", lancamentos.buscarPorIdentificador(idLancamento).getDescricao());
            assertEquals(valor, lancamentos.somarDebitosPorReferencia(contaId,
                    LancamentoConta.PREFIXO_REFERENCIA_BOLETO, instante.minusSeconds(1), instante.plusSeconds(1)));
        }
    }
}
