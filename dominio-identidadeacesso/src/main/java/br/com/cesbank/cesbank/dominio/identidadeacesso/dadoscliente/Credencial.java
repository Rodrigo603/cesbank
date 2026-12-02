package br.com.cesbank.cesbank.dominio.identidadeacesso.dadoscliente;

import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;
import org.apache.commons.lang3.Validate;
import org.jspecify.annotations.Nullable;

public final class Credencial {
  private ResumoSenha atual;
  private final List<ResumoSenha> historico;
  private @Nullable ContatoPendente contatoPendente;

  public Credencial(ResumoSenha atual, List<ResumoSenha> historico, Optional<ContatoPendente> pendente) {
    this.atual = Objects.requireNonNull(atual);
    this.historico = new ArrayList<>(Objects.requireNonNull(historico));
    this.contatoPendente = Objects.requireNonNull(pendente).orElse(null);
  }

  public static Credencial deSenha(String senha) {
    return new Credencial(resumir(senha), List.of(), Optional.empty());
  }

  public boolean confere(String senha) { return resumir(senha, atual.sal()).resumo().equals(atual.resumo()); }
  public boolean jaUsada(String senha) {
    return confere(senha) || historico.stream().anyMatch(r -> resumir(senha, r.sal()).resumo().equals(r.resumo()));
  }
  public void trocar(String senha) {
    Validate.isTrue(!jaUsada(senha), "A senha atual ou uma das quatro anteriores não pode ser reutilizada");
    historico.add(0, atual);
    while (historico.size() > 4) historico.removeLast();
    atual = resumir(senha);
  }
  public void pendurar(ContatoPendente pendente) { contatoPendente = Objects.requireNonNull(pendente); }
  public Optional<ContatoPendente> pendente() { return Optional.ofNullable(contatoPendente); }
  public void confirmarPendente() { Validate.validState(contatoPendente != null, "Não há contato pendente"); contatoPendente = null; }
  public ResumoSenha resumoAtual() { return atual; }
  public List<ResumoSenha> historico() { return List.copyOf(historico); }

  public static ResumoSenha resumir(String senha) {
    Validate.notBlank(senha, "Senha obrigatória");
    var sal = Base64.getEncoder().encodeToString(randomBytes());
    return resumir(senha, sal);
  }
  public static ResumoSenha resumir(String valor, String sal) {
    try {
      var digest = MessageDigest.getInstance("SHA-256");
      digest.update(sal.getBytes(StandardCharsets.UTF_8));
      digest.update(valor.getBytes(StandardCharsets.UTF_8));
      return new ResumoSenha(Base64.getEncoder().encodeToString(digest.digest()), sal);
    } catch (NoSuchAlgorithmException erro) { throw new IllegalStateException("SHA-256 indisponível", erro); }
  }
  private static byte[] randomBytes() { var bytes = new byte[16]; new SecureRandom().nextBytes(bytes); return bytes; }
}
