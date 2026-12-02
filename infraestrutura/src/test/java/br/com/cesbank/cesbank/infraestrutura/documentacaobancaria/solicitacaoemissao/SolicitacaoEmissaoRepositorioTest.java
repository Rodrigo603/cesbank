package br.com.cesbank.cesbank.infraestrutura.documentacaobancaria.solicitacaoemissao;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.com.cesbank.cesbank.dominio.documentacaobancaria.arquivogerado.*;
import br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao.*;
import br.com.cesbank.cesbank.infraestrutura.documentacaobancaria.arquivogerado.*;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import jakarta.persistence.EntityManager;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

@DataJpaTest
class SolicitacaoEmissaoRepositorioTest {
  @Autowired ISolicitacaoEmissaoRepositorioJpa jpa;
  @Autowired IArquivoGeradoRepositorioJpa arquivos;
  @Autowired EntityManager em;

  SolicitacaoEmissao nova(String cliente) {
    var filtro =
        new FiltroExtrato(
            new PeriodoExtrato(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)),
            Set.of("PIX", "TRANSFERENCIA"),
            Optional.of(NaturezaLancamento.DEBITO));
    return SolicitacaoEmissao.nova(
        cliente,
        "conta1",
        TipoEmissao.EXTRATO,
        FormatoArquivo.CSV,
        Optional.of(filtro),
        Optional.empty(),
        Instant.parse("2026-11-30T12:00:00Z"),
        30);
  }

  @Test
  void persisteFiltrosProtocoloArquivoEExpiracao() {
    var r = new SolicitacaoEmissaoRepositorio(jpa, arquivos, em);
    var ar = new ArquivoGeradoRepositorio(arquivos);
    var s = r.incluir(nova("cliente1"));
    var id = s.getIdentificador().orElseThrow();
    var a = ar.incluir(ArquivoGerado.novo(FormatoArquivo.CSV, new byte[] {1, 2, 3}));
    s.concluir(a.getIdentificador().orElseThrow());
    r.alterar(s);
    em.flush();
    em.clear();
    var lido = r.buscarPorIdentificador(id);
    assertEquals(s.getFiltro(), lido.getFiltro());
    assertEquals(s.getProtocolo(), lido.getProtocolo());
    assertEquals(s.getArquivo(), lido.getArquivo());
    assertEquals(List.of(id), r.vencidas(s.getExpiraEm(), 100));
    var servico =
        new SolicitacaoEmissaoServico(
            mock(ISegurancaServico.class),
            r,
            ar,
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty());
    servico.descartarExpirados(s.getExpiraEm());
    em.flush();
    em.clear();
    assertEquals(SituacaoEmissao.EXPIRADA, r.buscarPorIdentificador(id).getSituacao());
    assertTrue(ar.buscarPorIdentificador(a.getIdentificador().orElseThrow()).isDescartado());
    assertEquals(1, jpa.count());
    assertEquals(1, arquivos.count());
    assertTrue(r.vencidas(s.getExpiraEm(), 100).isEmpty());
  }

  @Test
  void protocoloEUnicoNoBanco() {
    var r = new SolicitacaoEmissaoRepositorio(jpa, arquivos, em);
    var s = r.incluir(nova("cliente1"));
    em.flush();
    var igual =
        new SolicitacaoEmissao(
            Optional.empty(),
            s.getProtocolo(),
            "cliente1",
            "conta1",
            s.getTipo(),
            s.getFormato(),
            s.getFiltro(),
            s.getTransacao(),
            s.getSolicitadoEm(),
            s.getExpiraEm(),
            SituacaoEmissao.SOLICITADA,
            Optional.empty(),
            Optional.empty());
    assertThrows(
        org.springframework.dao.DataIntegrityViolationException.class,
        () -> {
          r.incluir(igual);
          em.flush();
        });
  }
}
