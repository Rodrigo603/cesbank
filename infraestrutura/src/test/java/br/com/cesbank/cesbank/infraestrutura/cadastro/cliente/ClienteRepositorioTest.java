package br.com.cesbank.cesbank.infraestrutura.cadastro.cliente;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

@DataJpaTest
class ClienteRepositorioTest {
  @Autowired private IClienteRepositorioJpa jpa;
  @Autowired private jakarta.persistence.EntityManager em;

  @Test
  void conservaDadosAposLimparContexto() {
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
    var repo = new ClienteRepositorio(jpa);
    var salvo = repo.incluir(c);
    em.flush();
    em.clear();
    var buscado = repo.buscarPorIdentificador(salvo.getIdentificador().orElseThrow());
    assertEquals("Lua", buscado.nomeExibido());
    assertEquals(2, buscado.getContatos().size());
    assertEquals("52998224725", buscado.getCpf().toString());
    assertThrows(
        org.springframework.dao.DataIntegrityViolationException.class,
        () -> repo.incluir(buscado.getDadosCadastrais().criarCliente()));
  }

  @Test
  void identificadorInexistenteNaoRetornaNulo() {
    var repo = new ClienteRepositorio(jpa);
    assertThrows(
        java.util.NoSuchElementException.class,
        () ->
            repo.buscarPorIdentificador(
                new br.com.cesbank.cesbank.dominio.cadastro.cliente.ClienteIdentificador("999")));
  }
}
