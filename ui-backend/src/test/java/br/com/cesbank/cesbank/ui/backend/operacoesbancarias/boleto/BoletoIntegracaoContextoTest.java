package br.com.cesbank.cesbank.ui.backend.operacoesbancarias.boleto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mockStatic;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.Random;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.jayway.jsonpath.JsonPath;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.spi.IBoletoRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.DadosBancarios;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IContaBancariaRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.RejeicaoBoleto.Situacao;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.spi.IRejeicaoBoletoRepositorio;
import br.com.cesbank.cesbank.infraestrutura.contestacoes.contestacao.INotificacaoClienteRepositorioJpa;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.boleto.ExpiracaoRecursoBoleto;
import br.com.cesbank.cesbank.ui.backend.agendamentos.agendamento.ExecutorAgendamentos;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:f003-integracao;DB_CLOSE_DELAY=-1",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "cesbank.agendamentos.ativo=false",
    "cesbank.demonstracao.senha-beneficiario=senha-f003-teste",
    "cesbank.boleto.expiracao-cron=-",
    "cesbank.boleto.registro-arquivo=classpath:f003-integracao.csv"
})
class BoletoIntegracaoContextoTest {
    private static final String API = "/backend/operacoesbancarias/boleto/";
    private static final String RECURSO = "31000000-0000-4000-8000-000000000002";
    private static final String AGENDADO = "31000000-0000-4000-8000-000000000003";
    private static final String RECURSO_NAO_APRESENTADO = "31000000-0000-4000-8000-000000000004";

    @Autowired WebApplicationContext contexto;
    @Autowired IBoletoRepositorio boletos;
    @Autowired IContaBancariaRepositorio contas;
    @Autowired INotificacaoClienteRepositorioJpa avisos;
    @Autowired ExecutorAgendamentos executor;
    @Autowired IRejeicaoBoletoRepositorio rejeicoes;
    @Autowired ExpiracaoRecursoBoleto expiracao;

    @Test
    void avisaOBeneficiarioEEntregaOArquivoSoAoPagador() throws Exception {
        var mvc = mvc();
        mvc.perform(get("/backend/autenticacao").with(httpBasic("u", "u")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.boleto.buscar").value(true));
        mvc.perform(post(API + RECURSO + "/rejeitar").with(httpBasic("u", "u")).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"motivo\":\"Não reconhecido\"}"))
                .andExpect(status().isNoContent());
        assertTrue(avisos.findTop20ByClienteOrderByMomentoDescIdentificadorDesc("maria").stream()
                .anyMatch(aviso -> aviso.getMensagem().contains(RECURSO + "/interposicao")));
        var bytes = new byte[1024 * 1024];
        new Random(3).nextBytes(bytes);
        var arquivo = new MockMultipartFile("anexos", "evidencia.bin", MediaType.APPLICATION_OCTET_STREAM_VALUE, bytes);
        mvc.perform(multipart(API + RECURSO + "/recorrer").file(arquivo).param("justificativa", "Documento original")
                .with(httpBasic("u", "u")).with(csrf())).andExpect(status().isForbidden());
        var arquivoExcedente = new MockMultipartFile("anexos", "evidencia.bin",
                MediaType.APPLICATION_OCTET_STREAM_VALUE, new byte[bytes.length + 1]);
        mvc.perform(multipart(API + RECURSO + "/recorrer").file(arquivoExcedente)
                .param("justificativa", "Documento original").with(httpBasic("maria", "senha-f003-teste")).with(csrf()))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.mensagem").value("Cada anexo deve ter até 1 MB."));
        mvc.perform(multipart(API + RECURSO + "/recorrer").file(arquivo).param("justificativa", "Documento original")
                .with(httpBasic("maria", "senha-f003-teste")).with(csrf()))
                .andExpect(status().isNoContent());
        var evidencias = mvc.perform(get(API + RECURSO + "/recurso").with(httpBasic("u", "u")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.justificativa").value("Documento original"))
                .andReturn().getResponse().getContentAsString();
        String anexo = JsonPath.read(evidencias, "$.anexos[0]");
        var url = API + RECURSO + "/recurso/anexo/" + anexo;
        mvc.perform(get(url).with(httpBasic("u", "u"))).andExpect(status().isOk()).andExpect(content().bytes(bytes));
        mvc.perform(get(url).with(httpBasic("maria", "senha-f003-teste")))
                .andExpect(status().isForbidden());
    }

    @Test
    void agendaViaApiELiquidaUmaVezPeloDespachante() throws Exception {
        var mvc = mvc();
        var conta = contas.buscarPorDadosBancarios(DadosBancarios.cesbank("0001", "1000000001"));
        var contaId = conta.getIdentificador().orElseThrow();
        var id = new BoletoIdentificador(AGENDADO);
        var antes = conta.getSaldo();
        var hoje = Instant.parse("2026-12-09T13:00:00Z");
        var amanha = Instant.parse("2026-12-10T13:00:00Z");
        try (var relogio = mockStatic(Instant.class, CALLS_REAL_METHODS)) {
            relogio.when(Instant::now).thenReturn(hoje);
            var corpo = """
                    {"requisicao":"%s","conta":"%s","dataExecucao":"2026-12-10"}
                    """.formatted(UUID.randomUUID(), contaId);
            mvc.perform(post(API + AGENDADO + "/agendar").with(httpBasic("u", "u")).with(csrf())
                    .contentType(MediaType.APPLICATION_JSON).content(corpo))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.situacao").value("PROGRAMADO"));
            executor.varrer();
            assertEquals(antes, contas.buscarPorIdentificador(contaId).getSaldo());

            relogio.when(Instant::now).thenReturn(amanha);
            executor.varrer();
            executor.varrer();
            assertTrue(boletos.buscarPorIdentificador(id).getPagamento().isPresent());
            assertEquals(antes.subtrair(Dinheiro.reais("80.00")), contas.buscarPorIdentificador(contaId).getSaldo());
        }
    }

    @Test
    void mantemRejeicaoSoDepoisDoUltimoDiaDoPrazoPadrao() throws Exception {
        var mvc = mvc();
        var protocolo = RECURSO_NAO_APRESENTADO;
        var rejeitadoEm = Instant.parse("2026-12-09T13:00:00Z");
        var ultimoDia = Instant.parse("2026-12-14T13:00:00Z");
        var diaSeguinte = Instant.parse("2026-12-15T03:00:00Z");
        try (var relogio = mockStatic(Instant.class, CALLS_REAL_METHODS)) {
            relogio.when(Instant::now).thenReturn(rejeitadoEm);
            mvc.perform(post(API + protocolo + "/rejeitar").with(httpBasic("u", "u")).with(csrf())
                    .contentType(MediaType.APPLICATION_JSON).content("{\"motivo\":\"Não reconhecido\"}"))
                    .andExpect(status().isNoContent());
            var rejeicao = boletos.buscarPorIdentificador(new BoletoIdentificador(protocolo))
                    .getRejeicao().orElseThrow();

            relogio.when(Instant::now).thenReturn(ultimoDia);
            expiracao.encerrarVencidos();
            assertEquals(Situacao.AGUARDANDO_RECURSO, rejeicoes.buscarPorIdentificador(rejeicao).getSituacao());

            relogio.when(Instant::now).thenReturn(diaSeguinte);
            expiracao.encerrarVencidos();
            expiracao.encerrarVencidos();
            assertEquals(Situacao.MANTIDA, rejeicoes.buscarPorIdentificador(rejeicao).getSituacao());
        }
    }

    private MockMvc mvc() {
        return MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
    }
}
