package br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.spi.*;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Test;

class VinculoChavePixServicoTest {
  private static final Instant AGORA = Instant.parse("2026-12-01T12:00:00Z");

  private static final class Cenario {
    final ISegurancaServico seguranca = mock(ISegurancaServico.class);
    final IVinculoChavePixRepositorio vinculos = mock(IVinculoChavePixRepositorio.class);
    final IRequisicaoChavePixRepositorio requisicoes = mock(IRequisicaoChavePixRepositorio.class);
    final IIdentidadeChavesPixConsulta identidade = mock(IIdentidadeChavesPixConsulta.class);
    final IContaChavesPixConsulta contas = mock(IContaChavesPixConsulta.class);
    final IRegularidadeCadastralChavesPix regularidade =
        mock(IRegularidadeCadastralChavesPix.class);
    final IDictChavesPix dict = mock(IDictChavesPix.class);
    final IConfirmacaoPosseChavePix confirmacoes = mock(IConfirmacaoPosseChavePix.class);
    final Map<String, RequisicaoChavePix> registros = new HashMap<>();
    final VinculoChavePixServico servico;
    VinculoChavePix salvo;

    Cenario() {
      when(seguranca.possuiAutorizacao(anyString())).thenReturn(true);
      when(identidade.clienteAutenticado()).thenReturn("cliente1");
      when(contas.consultar("cliente1", "conta1"))
          .thenReturn(
              new TitularContaChavePix(
                  "cliente1",
                  "conta1",
                  TipoPessoa.PF,
                  "52998224725",
                  "Maria Souza",
                  true,
                  true,
                  true));
      when(regularidade.documentoRegular(anyString(), anyString())).thenReturn(true);
      when(regularidade.nomeCompativel(anyString(), anyString())).thenReturn(true);
      when(dict.disponivel(any())).thenReturn(true);
      when(vinculos.existeVigentePorChave(any())).thenReturn(false);
      when(vinculos.contarAtivosPorConta("conta1")).thenReturn(0);
      when(requisicoes.existePorIdentificador(any()))
          .thenAnswer(invocacao -> registros.containsKey(invocacao.getArgument(0).toString()));
      when(requisicoes.buscarPorIdentificador(any()))
          .thenAnswer(invocacao -> registros.get(invocacao.getArgument(0).toString()));
      when(requisicoes.incluir(any()))
          .thenAnswer(
              invocacao -> {
                RequisicaoChavePix registro = invocacao.getArgument(0);
                registros.put(registro.getIdentificador().orElseThrow().toString(), registro);
                return registro;
              });
      doAnswer(
              invocacao -> {
                RequisicaoChavePix registro = invocacao.getArgument(0);
                registros.put(registro.getIdentificador().orElseThrow().toString(), registro);
                return null;
              })
          .when(requisicoes)
          .alterar(any());
      when(vinculos.incluir(any()))
          .thenAnswer(
              invocacao -> {
                VinculoChavePix valor = invocacao.getArgument(0);
                salvo = copiarComId(valor, "1");
                return salvo;
              });
      servico =
          new VinculoChavePixServico(
              seguranca,
              vinculos,
              requisicoes,
              Optional.of(identidade),
              Optional.of(contas),
              Optional.of(regularidade),
              Optional.of(dict),
              Optional.of(confirmacoes));
    }

    private static VinculoChavePix copiarComId(VinculoChavePix valor, String id) {
      return new VinculoChavePix(
          Optional.of(new VinculoChavePixIdentificador(id)),
          valor.getCliente(),
          valor.getConta(),
          valor.getChave(),
          valor.getSituacao(),
          valor.getCriadoEm(),
          valor.getAtivadoEm(),
          valor.getExcluidoEm(),
          valor.getMotivoCadastro(),
          valor.getMotivoExclusao(),
          valor.getDesafio(),
          valor.getAuditoria());
    }

    ResultadoRequisicaoChavePix cadastrar(String requestId) {
      return servico.cadastrar(
          new PedidoCadastroChavePix(
              requestId,
              "conta1",
              TipoChavePix.CPF,
              Optional.of("52998224725"),
              MotivoOperacaoChavePix.SOLICITADO_PELO_USUARIO),
          AGORA);
    }
  }

  @Test
  void repeticaoDoMesmoRequestIdRetornaResultadoOriginalSemRepetirEfeitos() {
    var c = new Cenario();
    var requestId = UUID.randomUUID().toString();

    var primeira = c.cadastrar(requestId);
    var segunda = c.cadastrar(requestId);

    assertEquals(primeira, segunda);
    assertEquals("ATIVA", segunda.resultado().orElseThrow());
    verify(c.dict, times(1)).cadastrar(requestId, new ChavePix(TipoChavePix.CPF, "52998224725"),
        new TitularContaChavePix("cliente1", "conta1", TipoPessoa.PF, "52998224725", "Maria Souza", true, true, true));
    verify(c.vinculos, times(1)).incluir(any());
    verify(c.requisicoes).bloquearRequestId(requestId);
  }

  @Test
  void recusaGlobalEhPersistidaEReproduzidaSemNovaConsultaAoDict() {
    var c = new Cenario();
    var requestId = UUID.randomUUID().toString();
    when(c.dict.disponivel(any())).thenReturn(false);

    var primeira = c.cadastrar(requestId);
    var segunda = c.cadastrar(requestId);

    assertEquals(SituacaoRequisicaoChavePix.RECUSADA, primeira.situacao());
    assertEquals(Optional.of("ChaveJaExiste"), primeira.resultado());
    assertEquals(primeira, segunda);
    verify(c.dict, times(1)).disponivel(any());
    verify(c.vinculos, never()).incluir(any());
    verify(c.requisicoes).alterar(argThat(r -> r.getSituacao() == SituacaoRequisicaoChavePix.RECUSADA));
  }

  @Test
  void requestIdReutilizadoComOutroPayloadEhConflito() {
    var c = new Cenario();
    var requestId = UUID.randomUUID().toString();
    c.cadastrar(requestId);
    var outroPedido =
        new PedidoCadastroChavePix(
            requestId,
            "conta1",
            TipoChavePix.EMAIL,
            Optional.of("cliente@cesbank.com"),
            MotivoOperacaoChavePix.SOLICITADO_PELO_USUARIO);

    assertThrows(
      ConflitoIdempotenciaChavePixExcecao.class,
        () -> c.servico.cadastrar(outroPedido, AGORA.plusSeconds(1)));
    verify(c.dict, never()).disponivel(argThat(chave -> chave.tipo() == TipoChavePix.EMAIL));
    verify(c.vinculos, times(1)).incluir(any());
  }

  @Test
  void contaInativaNaoFazChamadaAoDictERegistraRecusa() {
    var c = new Cenario();
    when(c.contas.consultar("cliente1", "conta1"))
        .thenReturn(
            new TitularContaChavePix(
                "cliente1", "conta1", TipoPessoa.PF, "52998224725", "Maria Souza", false, true, true));

    var resultado = c.cadastrar(UUID.randomUUID().toString());

    assertEquals(SituacaoRequisicaoChavePix.RECUSADA, resultado.situacao());
    verifyNoInteractions(c.dict);
  }
}