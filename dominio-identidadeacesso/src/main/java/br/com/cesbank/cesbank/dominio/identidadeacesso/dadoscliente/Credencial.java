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
    var sal = Base64.getEncoder().encodeToString(randomBytes());
    return new Credencial(resumirSenha(senha, sal), List.of(), Optional.empty());
  }

  public boolean confere(String senha) { return confere(senha, atual); }
  private static boolean confere(String senha, ResumoSenha resumo) {
    var candidato = resumo.resumo().startsWith("pbkdf2$") ? resumirSenha(senha, resumo.sal()) : resumir(senha, resumo.sal());
    return MessageDigest.isEqual(candidato.resumo().getBytes(StandardCharsets.UTF_8), resumo.resumo().getBytes(StandardCharsets.UTF_8));
  }
  private static ResumoSenha resumirSenha(String senha, String sal) {
    Validate.notBlank(senha, "Senha obrigatória");
    var especificacao = new javax.crypto.spec.PBEKeySpec(senha.toCharArray(), Base64.getDecoder().decode(sal), 210_000, 256);
    try {
      var chave = javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(especificacao).getEncoded();
      return new ResumoSenha("pbkdf2$" + Base64.getEncoder().encodeToString(chave), sal);
    } catch (GeneralSecurityException e) { throw new IllegalStateException("PBKDF2 indisponível", e); }
    finally { especificacao.clearPassword(); }
  }
  public boolean jaUsada(String senha) {
    return confere(senha) || historico.stream().anyMatch(r -> confere(senha, r));
  }
  public void trocar(String senha) {
    Validate.isTrue(!jaUsada(senha), "A senha atual ou uma das quatro anteriores não pode ser reutilizada");
    historico.add(0, atual);
    while (historico.size() > 4) historico.removeLast();
    var sal = Base64.getEncoder().encodeToString(randomBytes());
    atual = resumirSenha(senha, sal);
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
