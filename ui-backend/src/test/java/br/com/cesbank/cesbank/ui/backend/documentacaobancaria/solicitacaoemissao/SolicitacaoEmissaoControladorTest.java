package br.com.cesbank.cesbank.ui.backend.documentacaobancaria.solicitacaoemissao;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import br.com.cesbank.cesbank.aplicacao.documentacaobancaria.solicitacaoemissao.*;
import br.com.cesbank.cesbank.aplicacao.documentacaobancaria.solicitacaoemissao.spi.*;
import br.com.cesbank.cesbank.dominio.documentacaobancaria.arquivogerado.*;
import br.com.cesbank.cesbank.dominio.documentacaobancaria.arquivogerado.spi.*;
import br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao.*;
import br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao.spi.*;
import dev.sauloaraujo.d5.framework.aplicacao.impl.ConsultaResultado;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class SolicitacaoEmissaoControladorTest {
  static final String BASE = "/backend/documentacaobancaria/solicitacao-emissao";
  ISolicitacaoEmissaoRepositorio repo = mock(ISolicitacaoEmissaoRepositorio.class);
  IArquivoGeradoRepositorio arquivos = mock(IArquivoGeradoRepositorio.class);
  ISolicitacaoEmissaoAplicacaoRepositorio consultas =
      mock(ISolicitacaoEmissaoAplicacaoRepositorio.class);
  IContaDocumentoConsulta contas = mock(IContaDocumentoConsulta.class);
  ITransacoesDocumentoConsulta transacoes = mock(ITransacoesDocumentoConsulta.class);
  IEmissorArquivo emissor = mock(IEmissorArquivo.class);
  ISegurancaServico seguranca = mock(ISegurancaServico.class);
  SolicitacaoEmissaoIdentificador id = new SolicitacaoEmissaoIdentificador("1");
  ArquivoGeradoIdentificador aid = new ArquivoGeradoIdentificador("1");
  SolicitacaoEmissao salvo;
  ContaDocumento conta = new ContaDocumento("conta1", "0001", "12345-6", "Titular");
  LancamentoDocumento operacao =
      new LancamentoDocumento(
          "t1",
          Instant.now(),
          "PIX",
          NaturezaLancamento.DEBITO,
          "Descrição original",
          "CONCLUIDA",
          new BigDecimal("10.50"),
          Optional.of(new ContraparteDocumento("Terceiro", "52998224725", "0012345-6")),
          Optional.of("AUT-1"));
  String pedido =
      """
      {"conta":"conta1","tipos":["PIX"],"natureza":"DEBITO","formato":"CSV","cliente":"forjado","prazoDias":999}
      """;

  MockMvc mvc(boolean identidade) {
    when(seguranca.possuiAutorizacao(anyString())).thenReturn(true);
    when(contas.propria("cliente1", "conta1")).thenReturn(conta);
    when(transacoes.tiposDisponiveis()).thenReturn(Set.of("PIX"));
    when(transacoes.extrato(anyString(), anyString(), any())).thenReturn(List.of(operacao));
    when(transacoes.comprovante("cliente1", "conta1", "t1"))
        .thenReturn(new ComprovanteOriginal(conta, operacao));
    when(repo.incluir(any()))
        .thenAnswer(
            i -> {
              var s = (SolicitacaoEmissao) i.getArgument(0);
              salvo =
                  new SolicitacaoEmissao(
                      Optional.of(id),
                      s.getProtocolo(),
                      s.getCliente(),
                      s.getConta(),
                      s.getTipo(),
                      s.getFormato(),
                      s.getFiltro(),
                      s.getTransacao(),
                      s.getSolicitadoEm(),
                      s.getExpiraEm(),
                      s.getSituacao(),
                      s.getArquivo(),
                      s.getFalha());
              return salvo;
            });
    when(repo.buscarPorIdentificador(id)).thenAnswer(i -> salvo);
    when(emissor.gerar(any(), any()))
        .thenAnswer(i -> ArquivoGerado.novo(i.getArgument(1), new byte[] {1, 2, 3}));
    when(arquivos.incluir(any()))
        .thenAnswer(
            i ->
                new ArquivoGerado(
                    Optional.of(aid),
                    ((ArquivoGerado) i.getArgument(0)).getFormato(),
                    Optional.of(new byte[] {1, 2, 3})));
    when(arquivos.buscarPorIdentificador(aid))
        .thenReturn(
            new ArquivoGerado(
                Optional.of(aid), FormatoArquivo.CSV, Optional.of(new byte[] {1, 2, 3})));
    var dominio =
        new SolicitacaoEmissaoServico(
            seguranca,
            repo,
            arquivos,
            identidade ? Optional.of(() -> "cliente1") : Optional.empty(),
            Optional.of(contas),
            Optional.of(transacoes),
            Optional.of(emissor));
    return MockMvcBuilders.standaloneSetup(
            new SolicitacaoEmissaoControlador(
                dominio, new SolicitacaoEmissaoAplicacaoServico(consultas, dominio), 30))
        .setControllerAdvice(new DocumentoErroManipulador())
        .build();
  }

  @Test
  void visualizacaoNaoRegistraPedidoEMascaraTerceiros() throws Exception {
    mvc(true)
        .perform(post(BASE + "/visualizar-extrato").contentType("application/json").content(pedido))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.lancamentos[0].contraparte.documento").value("***25"))
        .andExpect(jsonPath("$.lancamentos[0].contraparte.conta").value("...45-6"))
        .andExpect(jsonPath("$.lancamentos[0].valor").isString())
        .andExpect(jsonPath("$.lancamentos[0].valor").value("10.50"));
    verify(repo, never()).incluir(any());
  }

  @Test
  void exportaParaClienteAutenticadoEArquivoNaoFicaEmCache() throws Exception {
    var m = mvc(true);
    m.perform(post(BASE + "/exportar").contentType("application/json").content(pedido))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.situacao").value("GERADA"))
        .andExpect(jsonPath("$.disponivel").value(true));
    assertEquals("cliente1", salvo.getCliente());
    assertEquals(
        30 * 86400L, Duration.between(salvo.getSolicitadoEm(), salvo.getExpiraEm()).getSeconds());
    m.perform(get(BASE + "/1/arquivo"))
        .andExpect(status().isOk())
        .andExpect(header().string("Cache-Control", "no-store"))
        .andExpect(jsonPath("$.conteudoBase64").value("AQID"))
        .andExpect(jsonPath("$.tipoConteudo").value("text/csv; charset=UTF-8"));
    m.perform(get(BASE + "/1/visualizacao"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.conteudoBase64").doesNotExist());
  }

  @Test
  void segundaViaRegistraNovoPedidoSemEscreverNaTransacao() throws Exception {
    mvc(true)
        .perform(
            post(BASE + "/segunda-via")
                .contentType("application/json")
                .content("{\"conta\":\"conta1\",\"transacao\":\"t1\",\"formato\":\"PDF\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.tipo").value("SEGUNDA_VIA"));
    verify(transacoes).comprovante("cliente1", "conta1", "t1");
    assertEquals(Optional.of("t1"), salvo.getTransacao());
    assertEquals("52998224725", operacao.contraparte().orElseThrow().documento());
  }

  @Test
  void expiradoRetorna410SemLerBytes() throws Exception {
    var m = mvc(true);
    var s =
        SolicitacaoEmissao.nova(
            "cliente1",
            "conta1",
            TipoEmissao.SEGUNDA_VIA,
            FormatoArquivo.PDF,
            Optional.empty(),
            Optional.of("t1"),
            Instant.now().minusSeconds(31 * 86400L),
            30);
    s.concluir(aid);
    salvo =
        new SolicitacaoEmissao(
            Optional.of(id),
            s.getProtocolo(),
            s.getCliente(),
            s.getConta(),
            s.getTipo(),
            s.getFormato(),
            s.getFiltro(),
            s.getTransacao(),
            s.getSolicitadoEm(),
            s.getExpiraEm(),
            s.getSituacao(),
            s.getArquivo(),
            s.getFalha());
    m.perform(get(BASE + "/1/arquivo"))
        .andExpect(status().isGone())
        .andExpect(jsonPath("$.codigo").value("ArquivoExpirado"));
    verify(arquivos, never()).buscarPorIdentificador(any());
  }

  @Test
  void outroClienteNaoBaixaDocumento() throws Exception {
    var m = mvc(true);
    salvo =
        SolicitacaoEmissao.nova(
            "terceiro",
            "conta1",
            TipoEmissao.SEGUNDA_VIA,
            FormatoArquivo.PDF,
            Optional.empty(),
            Optional.of("t1"),
            Instant.now(),
            30);
    m.perform(get(BASE + "/1/arquivo")).andExpect(status().isNotFound());
    verify(arquivos, never()).buscarPorIdentificador(any());
  }

  @Test
  void pesquisaIgnoraClienteForjado() throws Exception {
    when(consultas.pesquisar(any())).thenReturn(new ConsultaResultado<>(List.of(), 0));
    mvc(true)
        .perform(get(BASE + "/pesquisa?cliente=forjado"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.resultado.total").value(0));
    verify(consultas).pesquisar(argThat(c -> c.cliente().equals("cliente1")));
  }

  @Test
  void erroDeGeracaoFicaNoHistoricoComoFalha() throws Exception {
    var m = mvc(true);
    doThrow(new IllegalStateException("Erro interno")).when(emissor).gerar(any(), any());
    m.perform(post(BASE + "/exportar").contentType("application/json").content(pedido))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.situacao").value("FALHADA"))
        .andExpect(jsonPath("$.disponivel").value(false));
    assertTrue(salvo.getFalha().isPresent());
    verify(arquivos, never()).incluir(any());
  }

  @Test
  void integracaoAusenteInforma503() throws Exception {
    mvc(false)
        .perform(get(BASE + "/inclusao"))
        .andExpect(status().isServiceUnavailable())
        .andExpect(jsonPath("$.codigo").value("IntegracaoPendente"));
  }

  @Test
  void exclusaoFisicaGenericaEProibida() throws Exception {
    var m = mvc(true);
    salvo =
        SolicitacaoEmissao.nova(
            "cliente1",
            "conta1",
            TipoEmissao.SEGUNDA_VIA,
            FormatoArquivo.PDF,
            Optional.empty(),
            Optional.of("t1"),
            Instant.now(),
            30);
    m.perform(post(BASE + "/1/excluir")).andExpect(status().isForbidden());
    verify(repo, never()).excluir(any());
  }
}
