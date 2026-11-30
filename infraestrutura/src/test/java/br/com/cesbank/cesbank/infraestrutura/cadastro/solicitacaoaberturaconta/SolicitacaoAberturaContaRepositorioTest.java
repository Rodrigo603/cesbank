package br.com.cesbank.cesbank.infraestrutura.cadastro.solicitacaoaberturaconta;

import static org.junit.jupiter.api.Assertions.*;

import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

@DataJpaTest
class SolicitacaoAberturaContaRepositorioTest {
  @Autowired private ISolicitacaoAberturaContaRepositorioJpa jpa;
  @Autowired private jakarta.persistence.EntityManager em;

  @Test
  void preservaAnexosERecusaTerminal() {
    var c =
        new br.com.cesbank.cesbank.dominio.cadastro.cliente.Cliente(
            java.util.Optional.empty(),
            new br.com.cesbank.cesbank.dominio.cadastro.cliente.Cpf("52998224725"),
            "Maria",
            java.util.Optional.of("Lua"),
            java.time.LocalDate.of(1990, 1, 1),
            java.time.LocalDate.of(2026, 11, 29),
            new br.com.cesbank.cesbank.dominio.cadastro.cliente.Endereco(
                "Rua", "Centro", "Recife", "PE", "50000000", "2611606"),
            java.util.List.of(
                new br.com.cesbank.cesbank.dominio.cadastro.cliente.Contato(
                    "TELEFONE", "MOVEL", "81", "999998888", true),
                new br.com.cesbank.cesbank.dominio.cadastro.cliente.Contato(
                    "EMAIL", "EMAIL", "", "a@example.com", true)),
            new br.com.cesbank.cesbank.dominio.cadastro.cliente.QualificacaoCliente(
                "123",
                new br.com.cesbank.cesbank.dominio.cadastro.cliente.RendaInformada(
                    new java.math.BigDecimal("3000.00"),
                    "MENSAL",
                    java.time.LocalDate.of(2026, 11, 1),
                    java.util.Optional.empty())));
    var s =
        new SolicitacaoAberturaConta(
            java.util.Optional.empty(),
            "2e3ee20c-24d9-4000-8000-a2b6dd85cc1d",
            c,
            java.util.List.of(
                new DocumentoCadastral(
                    "RG",
                    "1",
                    "52998224725",
                    java.time.LocalDate.of(2030, 1, 1),
                    "rg.pdf",
                    "ZG9jdW1lbnRv")),
            new AceiteTermos("1", "1", java.time.Instant.EPOCH, "web"),
            TipoContaSolicitada.CONTA_POUPANCA,
            SubtipoContaSolicitada.INDIVIDUAL,
            SituacaoSolicitacao.EM_ANALISE,
            java.util.Optional.empty(),
            java.util.Optional.empty());
    var repo = new SolicitacaoAberturaContaRepositorio(jpa);
    var salvo = repo.incluir(s);
    salvo.decidir(new DecisaoCadastro(false, "Restrição", "restricoes", java.time.Instant.EPOCH));
    repo.alterar(salvo);
    em.flush();
    em.clear();
    var lido = repo.buscarPorIdentificador(salvo.getIdentificador().orElseThrow());
    assertEquals(s.getDocumentos(), lido.getDocumentos());
    assertEquals(SituacaoSolicitacao.RECUSADA, lido.getSituacao());
    assertEquals("Lua", lido.criarCliente().nomeExibido());
    assertThrows(
        IllegalStateException.class,
        () -> lido.decidir(new DecisaoCadastro(true, "ok", "todos", java.time.Instant.EPOCH)));
  }
}
