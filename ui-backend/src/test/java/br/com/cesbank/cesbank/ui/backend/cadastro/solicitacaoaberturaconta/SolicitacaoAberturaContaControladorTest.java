package br.com.cesbank.cesbank.ui.backend.cadastro.solicitacaoaberturaconta;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class SolicitacaoAberturaContaControladorTest {
  @Test
  void respondeTextosEReaisCapacidadesSemAlterarAsReferencias() throws Exception {
    var refs =
        mock(
            br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.spi
                .IReferenciasCadastrais.class,
            withSettings()
                .extraInterfaces(
                    br.com.cesbank.cesbank.aplicacao.cadastro.solicitacaoaberturaconta.spi
                        .IInformacoesAberturaContaConsulta.class));
    when(((br.com.cesbank.cesbank.aplicacao.cadastro.solicitacaoaberturaconta.spi
                    .IInformacoesAberturaContaConsulta)
                refs)
            .informacoes())
        .thenReturn(
            new br.com.cesbank.cesbank.aplicacao.cadastro.solicitacaoaberturaconta.spi
                .IInformacoesAberturaContaConsulta.Informacoes(
                "academica-2026.12.1",
                "Termos para leitura",
                "academica-2026.12.1",
                "Privacidade para leitura",
                java.util.Set.of(
                    br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta
                        .SubtipoContaSolicitada.INDIVIDUAL),
                "Contas conjuntas indisponíveis"));
    var controlador =
        new SolicitacaoAberturaContaControlador(
            mock(br.com.cesbank.cesbank.dominio.cadastro.cliente.ClienteServico.class),
            mock(
                br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta
                    .SolicitacaoAberturaContaServico.class),
            mock(br.com.cesbank.cesbank.dominio.cadastro.cliente.spi.IClienteRepositorio.class),
            mock(
                br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.spi
                    .ISolicitacaoAberturaContaRepositorio.class),
            provedor(refs),
            vazio(),
            vazio());
    MockMvcBuilders.standaloneSetup(controlador)
        .setControllerAdvice(new CadastroErroManipulador())
        .build()
        .perform(get("/backend/cadastro/solicitacao-abertura-conta/informacoes"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.termosUso").value("Termos para leitura"))
        .andExpect(jsonPath("$.privacidade").value("Privacidade para leitura"))
        .andExpect(jsonPath("$.subtiposDisponiveis[0]").value("INDIVIDUAL"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"52998224725", "11144477735"})
  void recebeCadastroSemCodigoIbgeEConsultaReferenciaAntesDeConfirmar(String cpf) throws Exception {
    var clientes = mock(br.com.cesbank.cesbank.dominio.cadastro.cliente.ClienteServico.class);
    var solicitacoes =
        mock(
            br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta
                .SolicitacaoAberturaContaServico.class);
    var refs =
        mock(
            br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.spi
                .IReferenciasCadastrais.class);
    var validacao =
        mock(
            br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.spi.IValidacaoCadastral
                .class);
    var abertura =
        mock(
            br.com.cesbank.cesbank.aplicacao.cadastro.solicitacaoaberturaconta.spi
                .IAberturaContaIntegracao.class);
    when(solicitacoes.incluir(any()))
        .thenAnswer(
            invocacao -> {
              br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta
                      .SolicitacaoAberturaConta
                  s = invocacao.getArgument(0);
              return new br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta
                  .SolicitacaoAberturaConta(
                  java.util.Optional.of(
                      new br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta
                          .SolicitacaoAberturaContaIdentificador("1")),
                  s.getRequisicao(),
                  s.criarCliente(),
                  s.getDocumentos(),
                  s.getAceite(),
                  s.getTipoConta(),
                  s.getSubtipoConta(),
                  s.getSituacao(),
                  s.getDecisao(),
                  s.getContaCriada());
            });
    when(solicitacoes.analisar(any(), any(), any(), anyBoolean(), any()))
        .thenAnswer(
            invocacao -> {
              br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta
                      .SolicitacaoAberturaConta
                  s = invocacao.getArgument(0);
              var d =
                  new br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta
                      .DecisaoCadastro(
                      true, "Cadastro aprovado", "todos", invocacao.getArgument(4));
              s.decidir(d);
              return d;
            });
    when(clientes.incluir(any()))
        .thenAnswer(
            invocacao -> {
              br.com.cesbank.cesbank.dominio.cadastro.cliente.Cliente c = invocacao.getArgument(0);
              return new br.com.cesbank.cesbank.dominio.cadastro.cliente.Cliente(
                  java.util.Optional.of(
                      new br.com.cesbank.cesbank.dominio.cadastro.cliente.ClienteIdentificador(
                          "1")),
                  c.getCpf(),
                  c.getNomeCivil(),
                  c.getNomeSocial(),
                  c.getNascimento(),
                  c.getDataCadastro(),
                  c.getEndereco(),
                  c.getContatos(),
                  c.getQualificacao());
            });
    when(refs.limitesPara(any()))
        .thenReturn(
            new br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.spi
                .IReferenciasCadastrais.LimitesIniciais(
                new java.math.BigDecimal("1000.00"),
                new java.math.BigDecimal("200.00"),
                new java.math.BigDecimal("500.00"),
                new java.math.BigDecimal("300.00")));
    when(refs.codigoIbgePara("50000000", "Recife", "PE")).thenReturn("2611606");
    when(abertura.abrir(any())).thenReturn("conta1");
    var c =
        new SolicitacaoAberturaContaControlador(
            clientes,
            solicitacoes,
            mock(br.com.cesbank.cesbank.dominio.cadastro.cliente.spi.IClienteRepositorio.class),
            mock(
                br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.spi
                    .ISolicitacaoAberturaContaRepositorio.class),
            provedor(refs),
            provedor(validacao),
            provedor(abertura));
    var mvc =
        MockMvcBuilders.standaloneSetup(c)
            .setControllerAdvice(new CadastroErroManipulador())
            .build();
    mvc.perform(
            post("/backend/cadastro/solicitacao-abertura-conta/incluir")
                .contentType("application/json")
                .content(
                    """
                    {"requisicao":"2e3ee20c-24d9-4000-8000-a2b6dd85cc1d","cpf":"52998224725","nomeCivil":"Maria Silva","nomeSocial":"Lua Silva","nascimento":"1990-01-01","endereco":{"logradouro":"Rua A","bairro":"Centro","municipio":"Recife","uf":"PE","cep":"50000000"},"contatos":[{"categoria":"TELEFONE","tipo":"MOVEL","ddd":"81","valor":"999998888","principal":true},{"categoria":"EMAIL","tipo":"EMAIL","ddd":"","valor":"maria@example.com","principal":true}],"qualificacao":{"ocupacao":"123","renda":{"valor":"3000.00","periodicidade":"MENSAL","referencia":"2026-11-01","descricao":null}},"documentos":[{"tipo":"RG","numero":"123","cpf":"52998224725","validade":"2030-01-01","nomeArquivo":"rg.pdf","conteudoBase64":"ZG9jdW1lbnRv"}],"aceitouTermos":true,"aceitouPrivacidade":true,"versaoTermos":"2026.1","versaoPrivacidade":"2026.1","tipoConta":"CONTA_POUPANCA","subtipoConta":"INDIVIDUAL"}
                    """
                        .replace("52998224725", cpf)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.situacao").value("CONTA_CONFIRMADA"))
        .andExpect(jsonPath("$.nomeExibido").value("Lua Silva"))
        .andExpect(jsonPath("$.conta").value("conta1"));
    verify(refs).codigoIbgePara("50000000", "Recife", "PE");
    verify(abertura)
        .abrir(
            argThat(
                pedido ->
                    pedido.cliente().equals("1")
                        && pedido.referencia().contains("2e3ee20c-24d9-4000-8000-a2b6dd85cc1d")
                        && pedido.tipo().name().equals("CONTA_POUPANCA")
                        && pedido.subtipo().name().equals("INDIVIDUAL")
                        && pedido.limites().diario().compareTo(new java.math.BigDecimal("1000.00"))
                            == 0
                        && pedido.limites().noturno().compareTo(new java.math.BigDecimal("200.00"))
                            == 0
                        && pedido
                                .limites()
                                .porTransacao()
                                .compareTo(new java.math.BigDecimal("500.00"))
                            == 0
                        && pedido.limites().saque().compareTo(new java.math.BigDecimal("300.00"))
                            == 0));
    verify(clientes)
        .incluir(
            argThat(
                cliente ->
                    cliente.getEndereco().codigoIbge().equals("2611606")
                        && cliente.getEndereco().logradouro().equals("Rua A")
                        && cliente.getCpf().toString().equals(cpf)));
    verify(solicitacoes)
        .incluir(
            argThat(
                solicitacao ->
                    solicitacao.getDocumentos().stream()
                        .allMatch(documento -> documento.cpf().equals(cpf))));
  }

  @SuppressWarnings("unchecked")
  private static <T> ObjectProvider<T> provedor(T instancia) {
    ObjectProvider<T> p = mock(ObjectProvider.class);
    when(p.getIfAvailable()).thenReturn(instancia);
    return p;
  }

  @SuppressWarnings("unchecked")
  private static <T> ObjectProvider<T> vazio() {
    return mock(ObjectProvider.class);
  }

  @Test
  void dependenciaAusenteResponde503SemInventarResultado() throws Exception {
    var c =
        new SolicitacaoAberturaContaControlador(
            mock(br.com.cesbank.cesbank.dominio.cadastro.cliente.ClienteServico.class),
            mock(
                br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta
                    .SolicitacaoAberturaContaServico.class),
            mock(br.com.cesbank.cesbank.dominio.cadastro.cliente.spi.IClienteRepositorio.class),
            mock(
                br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.spi
                    .ISolicitacaoAberturaContaRepositorio.class),
            vazio(),
            vazio(),
            vazio());
    var mvc =
        MockMvcBuilders.standaloneSetup(c)
            .setControllerAdvice(new CadastroErroManipulador())
            .build();
    mvc.perform(get("/backend/cadastro/solicitacao-abertura-conta/inclusao"))
        .andExpect(status().isServiceUnavailable())
        .andExpect(jsonPath("$.codigo").value("IntegracaoPendente"))
        .andExpect(jsonPath("$.identificadorRequisicao").isNotEmpty())
        .andExpect(jsonPath("$.mensagem").isNotEmpty());
  }
}
