package br.com.cesbank.cesbank.infraestrutura.documentacaobancaria.solicitacaoemissao;

import static org.junit.jupiter.api.Assertions.*;

import br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao.*;
import br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao.spi.IContaDocumentoConsulta;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.LancamentoConta;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.TipoLancamento;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.*;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.contabancaria.ContaBancariaJpa;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.lancamentoconta.LancamentoContaJpa;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.transferencia.TransferenciaJpa;
import jakarta.persistence.EntityManager;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

@DataJpaTest
class DocumentoIntegracaoTest {
  @Autowired EntityManager em;
  @Autowired IDocumentoLancamentoLeituraJpa leitura;

  ContaBancaria conta(String cliente, String numero) {
    return ContaBancaria.abrir(
        "abertura-" + numero,
        cliente,
        DadosBancarios.cesbank("0001", numero),
        TipoConta.CACC,
        new Titular("Ana da Silva", "52998224725"),
        LimitesTransferencia.maximos());
  }

  IContaDocumentoConsulta consultaConta(ContaBancariaJpa propria, String cliente) {
    return (usuario, id) -> {
      if (!cliente.equals(usuario) || !propria.getIdentificador().toString().equals(id))
        throw new NoSuchElementException("Conta inexistente");
      return new ContaDocumento(id, "0001", "1000000001", "Ana da Silva");
    };
  }

  @Test
  void consultaRestringeTitularidadeDataTipoENaturezaComValoresExatos() {
    var propria = ContaBancariaJpa.de(conta("u", "1000000001"));
    var alheia = ContaBancariaJpa.de(conta("v", "2000000001"));
    em.persist(propria);
    em.persist(alheia);
    var dia = LocalDate.of(2026, 12, 1);
    var inicio = dia.atStartOfDay(PeriodoExtrato.FUSO).toInstant();
    for (var c : List.of(propria, alheia)) {
      for (var instante : List.of(inicio.minusSeconds(1), inicio, inicio.plusSeconds(86400))) {
        var lancamento =
            new LancamentoConta(
                Optional.empty(),
                new ContaBancariaIdentificador(c.getIdentificador().toString()),
                br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.NaturezaLancamento
                    .DEBITO,
                TipoLancamento.PIX,
                Dinheiro.reais("150.50"),
                instante,
                "referencia-" + instante,
                "Pix original");
        em.persist(LancamentoContaJpa.de(lancamento, c));
      }
    }
    em.flush();
    em.clear();
    var id = propria.getIdentificador().toString();
    var filtro =
        new FiltroExtrato(
            new PeriodoExtrato(dia, dia), Set.of("PIX"), Optional.of(NaturezaLancamento.DEBITO));
    var adaptador = new TransacoesDocumentoIntegracao(leitura, consultaConta(propria, "u"));
    var resultado = adaptador.extrato("u", id, filtro);
    assertEquals(1, resultado.size());
    assertEquals("150.50", resultado.getFirst().valor().toPlainString());
    assertEquals(inicio, resultado.getFirst().instante());
    assertTrue(
        adaptador
            .extrato(
                "u", id, new FiltroExtrato(filtro.periodo(), Set.of("OUTROS"), Optional.empty()))
            .isEmpty());
    assertThrows(NoSuchElementException.class, () -> adaptador.extrato("v", id, filtro));
    assertTrue(
        leitura
            .extrato("v", propria.getIdentificador(), inicio, inicio.plusSeconds(86400))
            .isEmpty());
    assertEquals(
        EnumSet.allOf(TipoLancamento.class).stream()
            .map(TipoLancamento::name)
            .collect(Collectors.toSet()),
        adaptador.tiposDisponiveis());
  }

  @Test
  void comprovanteAntigoPreservaRetratoSemConsultarCadastroAtualEAtendeAmbasAsPartes() {
    var a = conta("u", "1000000001");
    var b = conta("v", "2000000001");
    var pagadora = ContaBancariaJpa.de(a);
    var recebedora = ContaBancariaJpa.de(b);
    em.persist(pagadora);
    em.persist(recebedora);
    var origem = new ContaBancariaIdentificador(pagadora.getIdentificador().toString());
    var destino = new ContaBancariaIdentificador(recebedora.getIdentificador().toString());
    var instante = Instant.parse("2020-01-10T12:00:00Z");
    var id = IdentificadorPontaAPonta.gerar("12345678", instante, new Random(1));
    var t =
        Transferencia.iniciar(
            id,
            new IdRequisicao(UUID.randomUUID().toString()),
            "u",
            origem,
            destino,
            DestinoTransferencia.porDadosBancarios(b.getDadosBancarios()),
            Dinheiro.reais("25.00"),
            instante);
    t.efetivar(
        new Comprovante(
            id,
            instante,
            t.getValor(),
            FormaDestino.DADOS_BANCARIOS,
            new ParteComprovante(
                "Nome original", "***123456**", "12345678", "0001", "****0001", TipoConta.CACC),
            new ParteComprovante(
                "Outro original", "***987654**", "12345678", "0001", "****0002", TipoConta.CACC)),
        instante);
    em.persist(TransferenciaJpa.de(t, pagadora, recebedora));
    for (var participante : List.of(pagadora, recebedora)) {
      var natureza =
          participante == pagadora
              ? br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.NaturezaLancamento
                  .DEBITO
              : br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.NaturezaLancamento
                  .CREDITO;
      em.persist(
          LancamentoContaJpa.de(
              new LancamentoConta(
                  Optional.empty(),
                  new ContaBancariaIdentificador(participante.getIdentificador().toString()),
                  natureza,
                  TipoLancamento.TRANSFERENCIA_MESMA_INSTITUICAO,
                  t.getValor(),
                  instante,
                  id.toString(),
                  "Transferência original"),
              participante));
    }
    em.flush();
    em.clear();
    var consulta = new TransacoesDocumentoIntegracao(leitura, consultaConta(pagadora, "u"));
    var comprovante = consulta.comprovante("u", origem.toString(), id.toString());
    assertEquals("Nome original", comprovante.conta().titular());
    assertEquals("****0001", comprovante.conta().numero());
    assertEquals(instante, comprovante.operacao().instante());
    assertEquals(NaturezaLancamento.DEBITO, comprovante.operacao().natureza());
    var recebida =
        new TransacoesDocumentoIntegracao(leitura, consultaConta(recebedora, "v"))
            .comprovante("v", destino.toString(), id.toString());
    assertEquals(NaturezaLancamento.CREDITO, recebida.operacao().natureza());
    assertEquals("Outro original", recebida.conta().titular());
    var dia = instante.atZone(PeriodoExtrato.FUSO).toLocalDate();
    var filtro = new FiltroExtrato(new PeriodoExtrato(dia, dia), Set.of(), Optional.empty());
    var enviado = consulta.extrato("u", origem.toString(), filtro).getFirst();
    assertEquals("Outro original", enviado.contraparte().orElseThrow().nome());
    assertEquals("...0002", enviado.contraparte().orElseThrow().conta());
    assertFalse(enviado.contraparte().orElseThrow().documento().contains("987654"));
    var extratoRecebido =
        new TransacoesDocumentoIntegracao(leitura, consultaConta(recebedora, "v"))
            .extrato("v", destino.toString(), filtro)
            .getFirst();
    assertEquals("Nome original", extratoRecebido.contraparte().orElseThrow().nome());
    assertEquals("...0001", extratoRecebido.contraparte().orElseThrow().conta());
    assertTrue(leitura.comprovantesDoExtrato(999999L, Set.of(id.toString())).isEmpty());
    var arquivo =
        new EmissorArquivo()
            .gerar(
                new DocumentoParaEmissao(
                    "teste-integrado",
                    TipoEmissao.EXTRATO,
                    Instant.parse("2026-12-05T12:00:00Z"),
                    comprovante.conta(),
                    Optional.of(filtro),
                    List.of(enviado)),
                br.com.cesbank.cesbank.dominio.documentacaobancaria.arquivogerado.FormatoArquivo
                    .CSV);
    var csv = new String(arquivo.copiarConteudo(), java.nio.charset.StandardCharsets.UTF_8);
    assertTrue(csv.contains("Outro original"));
    assertTrue(csv.contains("...0002"));
    assertFalse(csv.contains("987654"));
    assertThrows(
        NoSuchElementException.class,
        () -> consulta.comprovante("outro", origem.toString(), id.toString()));
    assertEquals(
        SituacaoTransacao.EFETIVADA,
        em.find(TransferenciaJpa.class, id.toString()).paraDominio().getSituacao());
  }
}
