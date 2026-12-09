package br.com.cesbank.cesbank.dominio.identidadeacesso.dadoscliente;

import dev.sauloaraujo.d5.framework.dominio.IAgregado;
import java.security.SecureRandom;
import java.time.*;
import java.util.*;
import org.apache.commons.lang3.Validate;

public final class DadosCliente implements IAgregado<DadosClienteIdentificador> {
  private static final SecureRandom ALEATORIO_SEGURO = new SecureRandom();
  private final Optional<DadosClienteIdentificador> identificador;
  private final String cliente;
  private final String cpf;
  private final LocalDate nascimento;
  private final String nomeCivil;
  private final Optional<String> nomeSocial;
  private Contato contato;
  private final Credencial credencial;
  private final List<RegistroAuditoria> auditoria;

  public DadosCliente(Optional<DadosClienteIdentificador> identificador, String cliente, String cpf,
      LocalDate nascimento, String nomeCivil, Optional<String> nomeSocial, Contato contato,
      Credencial credencial, List<RegistroAuditoria> auditoria) {
    this.identificador = Objects.requireNonNull(identificador);
    this.cliente = Validate.notBlank(cliente, "Cliente obrigatório");
    this.cpf = Validate.notBlank(cpf, "CPF obrigatório");
    this.nascimento = Objects.requireNonNull(nascimento);
    this.nomeCivil = Validate.notBlank(nomeCivil, "Nome civil obrigatório");
    this.nomeSocial = Objects.requireNonNull(nomeSocial);
    this.contato = Objects.requireNonNull(contato);
    this.credencial = Objects.requireNonNull(credencial);
    this.auditoria = new ArrayList<>(Objects.requireNonNull(auditoria));
  }

  public void alterarSenha(String atual, String nova, String canal, Instant instante) {
    Validate.isTrue(credencial.confere(atual), "Senha atual inválida");
    validarNovaSenha(nova);
    credencial.trocar(nova);
    registrar("ALTERACAO_SENHA", canal, "Senha alterada sem registrar conteúdo", instante);
  }

  public String solicitarContato(String tipo, String valor, String canal, Instant instante) {
    var tipoNormalizado = Validate.notBlank(tipo, "Tipo de contato obrigatório").toUpperCase(Locale.ROOT);
    Validate.isTrue(tipoNormalizado.equals("EMAIL") || tipoNormalizado.equals("TELEFONE"),
        "Tipo de contato inválido");
    Validate.notBlank(valor, "Valor de contato obrigatório");
    var codigo = String.format("%06d", ALEATORIO_SEGURO.nextInt(1_000_000));
    credencial.pendurar(new ContatoPendente(tipoNormalizado, valor,
        Credencial.resumir(codigo, "contato").resumo(), instante.plusSeconds(300)));
    registrar("SOLICITACAO_CONTATO", canal, "Novo contato pendente: " + mascarar(valor), instante);
    return codigo;
  }

  public void confirmarContato(String codigo, Instant instante) {
    var pendente = credencial.pendente().orElseThrow(() -> new IllegalStateException("Não há contato pendente"));
    Validate.validState(instante.isBefore(pendente.expiraEm()), "Código de confirmação expirado");
    Validate.isTrue(Credencial.resumir(codigo, "contato").resumo().equals(pendente.codigoResumo()), "Código inválido");
    contato = switch (pendente.tipo().toUpperCase(Locale.ROOT)) {
      case "EMAIL" -> new Contato(pendente.valor(), contato.telefone());
      case "TELEFONE" -> new Contato(contato.email(), pendente.valor());
      default -> throw new IllegalArgumentException("Tipo de contato inválido");
    };
    credencial.confirmarPendente();
    registrar("CONFIRMACAO_CONTATO", "WEB", "Contato confirmado: " + mascarar(pendente.valor()), instante);
  }

  public void solicitarCorrecao(String documentos, Instant instante) {
    registrar("CORRECAO_DADOS_CIVIS", "WEB", "Solicitação recebida com documentos: " + mascarar(documentos), instante);
  }

  private void registrar(String tipo, String canal, String detalhe, Instant instante) {
    auditoria.add(new RegistroAuditoria(tipo, canal, detalhe, Objects.requireNonNull(instante)));
  }
  public void validarNovaSenha(String senha) {
    Validate.notBlank(senha, "Nova senha obrigatória");
    Validate.isTrue(senha.length() >= 8, "A senha deve ter ao menos 8 caracteres");
    Validate.isTrue(senha.chars().anyMatch(Character::isLetter) && senha.chars().anyMatch(Character::isDigit), "A senha deve conter letras e números");
    Validate.isTrue(!senha.matches(".*(.)\\1\\1.*"), "A senha não pode repetir o mesmo caractere três vezes");
    Validate.isTrue(!contemSequencia(senha), "A senha não pode conter sequência simples");
    var cpfNormalizado = cpf.replaceAll("\\D", "");
    Validate.isTrue(!senha.contains(cpfNormalizado), "A senha não pode conter o CPF");
    var nascimentoNumeros = nascimento.toString().replace("-", "");
    var nascimentoInvertido = String.format("%02d%02d%04d", nascimento.getDayOfMonth(),
        nascimento.getMonthValue(), nascimento.getYear());
    Validate.isTrue(!senha.contains(nascimentoNumeros) && !senha.contains(nascimentoInvertido),
        "A senha não pode conter a data de nascimento");
  }
  private static boolean contemSequencia(String senha) {
    for (var i = 0; i + 2 < senha.length(); i++) {
      var a = Character.toLowerCase(senha.charAt(i));
      var b = Character.toLowerCase(senha.charAt(i + 1));
      var c = Character.toLowerCase(senha.charAt(i + 2));
      if ((b == a + 1 && c == b + 1) || (b == a - 1 && c == b - 1)) return true;
    }
    return false;
  }
  private static String mascarar(String valor) { return valor.length() <= 4 ? "****" : valor.substring(0, 2) + "***" + valor.substring(valor.length() - 2); }

  @Override public Optional<DadosClienteIdentificador> getIdentificador() { return identificador; }
  public String getCliente() { return cliente; }
  public String getCpf() { return cpf; }
  public LocalDate getNascimento() { return nascimento; }
  public String getNomeCivil() { return nomeCivil; }
  public Optional<String> getNomeSocial() { return nomeSocial; }
  public Contato getContato() { return contato; }
  public Credencial getCredencial() { return credencial; }
  public List<RegistroAuditoria> getAuditoria() { return List.copyOf(auditoria); }
}
