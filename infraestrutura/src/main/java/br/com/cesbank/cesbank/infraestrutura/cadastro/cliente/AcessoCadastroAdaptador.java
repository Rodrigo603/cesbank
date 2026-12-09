package br.com.cesbank.cesbank.infraestrutura.cadastro.cliente;

import br.com.cesbank.cesbank.aplicacao.cadastro.solicitacaoaberturaconta.spi.IAcessoCadastro;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.*;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.spi.*;
import br.com.cesbank.cesbank.dominio.identidadeacesso.dadoscliente.Credencial;
import br.com.cesbank.cesbank.dominio.identidadeacesso.dadoscliente.DadosCliente;
import br.com.cesbank.cesbank.dominio.identidadeacesso.dadoscliente.RegistroAuditoria;
import br.com.cesbank.cesbank.dominio.identidadeacesso.dadoscliente.spi.IDadosClienteRepositorio;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.*;
import org.apache.commons.lang3.Validate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AcessoCadastroAdaptador implements IAcessoCadastro, IVinculoAcessoCadastro {
  private final EntityManager em;
  private final IClienteRepositorio clientes;
  private final IDadosClienteRepositorio dados;

  public AcessoCadastroAdaptador(
      EntityManager em, IClienteRepositorio clientes, IDadosClienteRepositorio dados) {
    this.em = Objects.requireNonNull(em);
    this.clientes = Objects.requireNonNull(clientes);
    this.dados = Objects.requireNonNull(dados);
  }

  @Override
  @Transactional
  public void criar(ClienteIdentificador id, String login, String senha) {
    Validate.matchesPattern(
        Objects.requireNonNull(login),
        "[a-z][a-z0-9._-]{2,49}",
        "Login deve ter 3 a 50 caracteres, iniciando por letra minúscula");
    Validate.isTrue(!Set.of("a", "u", "anonymoususer").contains(login), "Login reservado");
    var j =
        em.find(
            ClienteJpa.class,
            Long.valueOf(Objects.requireNonNull(id).toString()),
            LockModeType.PESSIMISTIC_WRITE);
    if (j == null) throw new NoSuchElementException("Cliente inexistente");
    Validate.validState(
        !possuiCliente(id.toString()), "O cadastro já possui acesso; utilize o login existente");
    Validate.isTrue(em.find(AcessoCadastroJpa.class, login) == null, "Login já cadastrado");
    try {
      dados.buscarPorCliente(login);
      throw new IllegalArgumentException("Login já cadastrado");
    } catch (NoSuchElementException inexistente) {
      /* Login livre na fonte existente de F6. */
    }
    var c = clientes.buscarPorIdentificador(id);
    var email =
        c.getContatos().stream()
            .filter(v -> v.categoria().equals("EMAIL") && v.principal())
            .findFirst()
            .orElseThrow()
            .valor();
    var telefone =
        c.getContatos().stream()
            .filter(v -> v.categoria().equals("TELEFONE") && v.principal())
            .findFirst()
            .orElseThrow();
    var d =
        new DadosCliente(
            Optional.empty(),
            login,
            c.getCpf().toString(),
            c.getNascimento(),
            c.getNomeCivil(),
            c.getNomeSocial(),
            new br.com.cesbank.cesbank.dominio.identidadeacesso.dadoscliente.Contato(
                email, telefone.ddd() + telefone.valor()),
            Credencial.deSenha(senha),
            List.of(
                new RegistroAuditoria(
                    "CRIACAO_ACESSO",
                    "WEB",
                    "Acesso vinculado ao cadastro aprovado",
                    Instant.now())));
    d.validarNovaSenha(senha);
    dados.incluir(d);
    em.persist(new AcessoCadastroJpa(login, j));
    em.flush();
  }

  @Override
  @Transactional(readOnly = true)
  public Optional<ClienteIdentificador> porLogin(String login) {
    return Optional.ofNullable(em.find(AcessoCadastroJpa.class, Objects.requireNonNull(login)))
        .map(a -> new ClienteIdentificador(a.cliente()));
  }

  @Override
  @Transactional(readOnly = true)
  public boolean possuiCliente(String cliente) {
    return em.createQuery(
                "select count(a) from AcessoCadastroJpa a where str(a.cliente.identificador)=:id",
                Long.class)
            .setParameter("id", Objects.requireNonNull(cliente))
            .getSingleResult()
        > 0;
  }
}
