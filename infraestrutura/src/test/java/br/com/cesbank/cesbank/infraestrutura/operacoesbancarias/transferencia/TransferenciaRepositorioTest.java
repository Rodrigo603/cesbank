package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.transferencia;

import static org.junit.jupiter.api.Assertions.*;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.*;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.contabancaria.*;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

@DataJpaTest
class TransferenciaRepositorioTest {
  static final Instant AGORA = Instant.parse("2026-12-01T17:00:00Z");
  @Autowired ITransferenciaRepositorioJpa jpa;
  @Autowired IContaBancariaRepositorioJpa contasJpa;
  @Autowired EntityManager em;

  ContaBancaria conta(ContaBancariaRepositorio contas, String numero, String cliente) {
    return contas.incluir(
        new ContaBancaria(
            Optional.empty(),
            cliente,
            DadosBancarios.cesbank("0001", numero),
            TipoConta.CACC,
            new Titular("Maria Souza de Oliveira", "12345678901"),
            true,
            Dinheiro.reais("1000.00"),
            Dinheiro.reais("0.00"),
            LimitesTransferencia.maximos(), Optional.empty()));
  }

  Transferencia efetivada(
      ContaBancaria origem, ContaBancaria destino, String idRequisicao, String sufixo) {
    var id = new IdentificadorPontaAPonta("E12345678202612011700" + sufixo);
    var t =
        Transferencia.iniciar(
            id,
            new IdRequisicao(idRequisicao),
            "cliente1",
            origem.getIdentificador().orElseThrow(),
            destino.getIdentificador().orElseThrow(),
            DestinoTransferencia.porDadosBancarios(destino.getDadosBancarios()),
            Dinheiro.reais("150.00"),
            AGORA);
    t.efetivar(
        new Comprovante(
            id,
            AGORA,
            Dinheiro.reais("150.00"),
            FormaDestino.DADOS_BANCARIOS,
            ParteComprovante.de(origem),
            ParteComprovante.de(destino)),
        AGORA);
    return t;
  }

  @Test
  void persisteComprovanteHistoricoESomaDoDia() {
    var contas = new ContaBancariaRepositorio(contasJpa, em);
    var r = new TransferenciaRepositorio(jpa, contasJpa);
    var origem = conta(contas, "1111", "cliente1");
    var destino = conta(contas, "2222", "cliente2");
    var idRequisicao = "ec9dfa64-7b3c-4a91-9f2e-426655440000";
    r.incluir(efetivada(origem, destino, idRequisicao, "aB3xY9kL2mQ"));
    em.flush();
    em.clear();

    var lida = r.buscarPorIdRequisicao(new IdRequisicao(idRequisicao));
    assertEquals(SituacaoTransacao.EFETIVADA, lida.getSituacao());
    assertEquals(2, lida.getHistorico().size());
    assertEquals("***456789**", lida.getComprovante().orElseThrow().recebedor().documento());
    assertEquals(
        Dinheiro.reais("150.00"),
        r.somarTransferidoPorContaOrigem(
            origem.getIdentificador().orElseThrow(),
            AGORA.minusSeconds(60),
            AGORA.plusSeconds(60)));
    assertEquals(
        Dinheiro.reais("0.00"),
        r.somarTransferidoPorContaOrigem(
            origem.getIdentificador().orElseThrow(), AGORA.plusSeconds(1), AGORA.plusSeconds(60)));

    lida.devolver(MotivoDevolucao.MD06, AGORA.plusSeconds(10));
    r.alterar(lida);
    em.flush();
    em.clear();
    var devolvida = r.buscarPorIdentificador(lida.getIdentificador().orElseThrow());
    assertEquals(SituacaoTransacao.DEVOLVIDA, devolvida.getSituacao());
    assertEquals(3, devolvida.getHistorico().size());
  }

  @Test
  void idRequisicaoEUnicoNoBanco() {
    var contas = new ContaBancariaRepositorio(contasJpa, em);
    var r = new TransferenciaRepositorio(jpa, contasJpa);
    var origem = conta(contas, "3333", "cliente1");
    var destino = conta(contas, "4444", "cliente2");
    var idRequisicao = "0b1c2d3e-4f50-4a61-8b72-c3d4e5f60718";
    r.incluir(efetivada(origem, destino, idRequisicao, "AAAAAAAAAAA"));
    em.flush();
    r.incluir(efetivada(origem, destino, idRequisicao, "BBBBBBBBBBB"));
    assertThrows(DataIntegrityViolationException.class, () -> jpa.flush());
  }

  @Test
  void localizaContaPorDadosBancarios() {
    var contas = new ContaBancariaRepositorio(contasJpa, em);
    var criada = conta(contas, "5555", "cliente1");
    assertEquals(
        criada.getIdentificador(),
        contas.buscarPorDadosBancarios(DadosBancarios.cesbank("0001", "5555")).getIdentificador());
    assertThrows(
        NoSuchElementException.class,
        () -> contas.buscarPorDadosBancarios(DadosBancarios.cesbank("0001", "9999")));
  }
}
